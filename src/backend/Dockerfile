# Superseded by the Sprint 22 modular monolith root-context Dockerfile.
#
# The backend image is now built from the repository root so that the single
# Quarkus fast-jar can include Core + the 10 plugin-*-lib modules and the shared
# persistence/SDK artifacts:
#
#   docker build -f deployments/docker/Dockerfile.backend \
#     -t openerp/openerp-backend:sme-local .
#
# See deployments/docker/Dockerfile.backend, docker-compose.yml and
# DES-ARCH-S22-001 §7.1. The old standalone src/backend Dockerfile (which
# copied the Docker CLI and ran per-tenant plugin containers) is removed.
