# Sprint 19 K8s/OCI smoke

Bo manifest toi thieu de kiem chung dong goi/trien khai that cho `TASK-574` /
`AC-S19-30`. Khong dung profile `%test`, khong bat `noop` cho deployer/image
builder.

## Thanh phan

| File | Vai tro |
| :--- | :--- |
| `namespace.yaml` | Namespace `openerp-smoke` |
| `postgres.yaml`, `redis.yaml` | PostgreSQL 16 + Redis 7 that cho smoke |
| `backend.yaml`, `web.yaml` | Deployment/Service backend Quarkus va web nginx |
| `smoke-job.yaml` | Job curl kiem tra live/ready, web shell, auth error envelope va proxy |
| `images/Dockerfile.web` | Build web production tu repo root cho smoke |
| `images/nginx.conf` | SPA fallback + proxy `/api/`, `/plugins-runtime/` |
| `secret.example.yaml` | Mau Secret; khong nam trong kustomization |
| `ci/sprint19-smoke.yml` | Workflow mau (repo chua co `.github/workflows/`) |

Secret `openerp-smoke-secrets` do script tao bang gia tri ngau nhien, hoac tu
bien moi truong `SMOKE_POSTGRES_PASSWORD`, `SMOKE_REDIS_PASSWORD`,
`SMOKE_AES_KEY`. Khong commit credential.

## Chay

```bash
node scripts/smoke-k8s.mjs --help

# Validate manifest offline (mac dinh khi khong co cluster)
node scripts/smoke-k8s.mjs --dry-run

# Day image len OCI registry that va pull lai
node scripts/smoke-k8s.mjs --registry-only --registry localhost:5001 \
  --backend-image open-erp/backend:dev --web-image open-erp/web:dev --skip-build

# Smoke tren cluster hien tai
node scripts/smoke-k8s.mjs --cluster

# Tao kind cluster, build image, load image, deploy, smoke, cleanup
node scripts/smoke-k8s.mjs --cluster --create-kind-cluster --build
```

`--build` yeu cau cap JWT key dev da ton tai trong
`src/backend/src/main/resources`; chay `npm run keys:jwt` truoc (workflow CI
sinh key tam thoi bang `node scripts/dev/generate_jwt_keys.js --force`).

Khi khong co cluster, script chi render/validate YAML va in `BLOCKED`, khong
tuyen bo PASS. Dung `--require-cluster` trong CI de fail thay vi blocked.
