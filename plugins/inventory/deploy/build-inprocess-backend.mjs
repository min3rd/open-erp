#!/usr/bin/env node
/**
 * Sprint 13 QA integration helper — compose an in-process backend that
 * actually contains the inventory plugin's JAX-RS resources and UI assets.
 *
 * The stock dev backend cannot serve `/api/v1/inventory/*` in inprocess mode:
 * Quarkus indexes JAX-RS classes at build time, and `inventory` is absent from
 * `scripts/onprem/build-backend-bundle.mjs`. This script copies the on-prem
 * bundle descriptor into `.tmp`, keeps only the inventory plugin, adds the
 * `pu-inventory` persistence unit, and builds a fast-jar there. No tracked
 * backend source, pom, or migration is changed.
 *
 * Usage:
 *   node plugins/inventory/deploy/build-inprocess-backend.mjs
 *   node plugins/inventory/deploy/build-inprocess-backend.mjs --run
 *
 * `--run` starts the built backend with the QA env; override env vars as needed.
 */
import { spawnSync } from 'node:child_process';
import { copyFileSync, cpSync, existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '../../..');
const SRC_POM = `${ROOT}/deployments/onprem/backend-bundle/pom.xml`;
const SRC_RES = `${ROOT}/deployments/onprem/backend-bundle/src/main/resources`;
const OUT = process.env.S13_BUNDLE_OUT || `${ROOT}/.tmp/s13-onprem-minimal`;
const POM = `${OUT}/pom.xml`;
const RES = `${OUT}/src/main/resources/application.properties`;

function run(command, args, cwd = ROOT) {
  console.log(`==> ${command} ${args.join(' ')}`);
  const result = spawnSync(command, args, { cwd, stdio: 'inherit', shell: process.platform === 'win32' });
  if (result.status !== 0) throw new Error(`${command} exited with ${result.status}`);
}

mkdirSync(`${OUT}/src/main/resources`, { recursive: true });
cpSync(SRC_RES, `${OUT}/src/main/resources`, { recursive: true });

let pom = readFileSync(SRC_POM, 'utf8');
pom = pom.replace('<property name="plugins.dir" value="${project.basedir}/../../../plugins"/>',
  `<property name="plugins.dir" value="${ROOT}/plugins"/>`);
const pluginDep = /<dependency>\s*<groupId>com\.vn9melody\.openerp\.plugins<\/groupId>\s*<artifactId>plugin-[a-z-]+<\/artifactId>[\s\S]*?<\/dependency>/g;
pom = pom.replace(pluginDep, '');
const inventoryDep = `        <dependency>
            <groupId>com.vn9melody.openerp.plugins</groupId>
            <artifactId>plugin-inventory</artifactId>
            <version>\${plugin.version}</version>
            <classifier>lib</classifier>
        </dependency>
`;
pom = pom.replace('        <dependency>\n            <groupId>io.quarkus</groupId>',
  inventoryDep + '        <dependency>\n            <groupId>io.quarkus</groupId>');
const anchor = '<property name="out.dir" value="${project.build.outputDirectory}"/>';
const close = '                            </target>';
const a = pom.indexOf(anchor);
const b = pom.indexOf(close, a);
if (a < 0 || b < 0) throw new Error('antrun markers not found');
pom = pom.slice(0, a + anchor.length) + `
                                <copy todir="\${out.dir}/META-INF/plugin-ui/inventory" failonerror="false">
                                    <fileset dir="\${plugins.dir}/inventory/src/main/resources/META-INF/resources"/>
                                </copy>
                                <copy todir="\${out.dir}/plugin-migrations/inventory">
                                    <fileset dir="\${plugins.dir}/inventory/migrations"/>
                                </copy>
                                <copy file="\${plugins.dir}/inventory/plugin.json"
                                      tofile="\${out.dir}/META-INF/openerp/plugin-manifests/inventory.json"/>
` + pom.slice(b);
writeFileSync(POM, pom);

const pluginProps = readFileSync(`${ROOT}/plugins/inventory/src/main/resources/application.properties`, 'utf8');
const puProps = pluginProps.split('\n').filter((line) => line.startsWith('quarkus.hibernate-orm."pu-inventory"')
  || line.startsWith('plugin.schema.')).join('\n');
appendFileSyncOnce(RES, `
# Sprint 13 inventory persistence unit, plus the default core PU.
${puProps}
quarkus.hibernate-orm.datasource=<default>
quarkus.hibernate-orm.packages=com.vn9melody.openerp.modules,com.vn9melody.openerp.core
`);

run('mvn', ['-q', '-f', `${ROOT}/plugins/inventory/pom.xml`, 'install', '-DskipTests']);
run('mvn', ['-f', POM, 'clean', 'package', '-DskipTests', '-Dquarkus.package.type=fast-jar']);
const app = `${OUT}/target/quarkus-app/quarkus-run.jar`;
if (!existsSync(app)) throw new Error(`missing built app: ${app}`);
console.log(`BUILT ${app}`);

if (process.argv.includes('--run')) {
  const env = {
    ...process.env,
    QUARKUS_HTTP_PORT: process.env.QUARKUS_HTTP_PORT || '8088',
    QUARKUS_DATASOURCE_JDBC_URL: process.env.QUARKUS_DATASOURCE_JDBC_URL || 'jdbc:postgresql://localhost:5432/openerp_qa_s13',
    QUARKUS_DATASOURCE_USERNAME: process.env.QUARKUS_DATASOURCE_USERNAME || 'openerp',
    QUARKUS_DATASOURCE_PASSWORD: process.env.QUARKUS_DATASOURCE_PASSWORD || 'openerp_dev_password',
    QUARKUS_DATASOURCE_READ_JDBC_URL: process.env.QUARKUS_DATASOURCE_READ_JDBC_URL || 'jdbc:postgresql://localhost:5432/openerp_qa_s13',
    QUARKUS_DATASOURCE_READ_USERNAME: process.env.QUARKUS_DATASOURCE_READ_USERNAME || 'openerp',
    QUARKUS_DATASOURCE_READ_PASSWORD: process.env.QUARKUS_DATASOURCE_READ_PASSWORD || 'openerp_dev_password',
    QUARKUS_REDIS_HOSTS: process.env.QUARKUS_REDIS_HOSTS || 'redis://:openerp_redis_password@localhost:6379',
    OPENERP_PLUGIN_MIGRATIONS_DIR: process.env.OPENERP_PLUGIN_MIGRATIONS_DIR || `${ROOT}/.tmp/plugin-migrations`,
    OPENERP_PLUGIN_RUNTIME_MODE: 'inprocess',
    OPENERP_PLUGIN_BUNDLE_MANIFEST: process.env.OPENERP_PLUGIN_BUNDLE_MANIFEST || `${ROOT}/.tmp/s13-onprem-bundle.json`,
    MP_JWT_VERIFY_PUBLICKEY_LOCATION: process.env.MP_JWT_VERIFY_PUBLICKEY_LOCATION || `file:${ROOT}/.tmp/s13-jwt/publicKey.pem`,
    SMALLRYE_JWT_SIGN_KEY_LOCATION: process.env.SMALLRYE_JWT_SIGN_KEY_LOCATION || `file:${ROOT}/.tmp/s13-jwt/privateKey.pem`,
  };
  const java = spawnSync('java', ['-Dquarkus.profile=dev', '-jar', app], { cwd: ROOT, env, stdio: 'inherit', shell: process.platform === 'win32' });
  if (java.status !== 0) throw new Error(`backend exited with ${java.status}`);
}

function appendFileSyncOnce(path, text) {
  const current = existsSync(path) ? readFileSync(path, 'utf8') : '';
  const marker = '# Sprint 13 inventory persistence unit';
  if (!current.includes(marker)) writeFileSync(path, current + text);
}
