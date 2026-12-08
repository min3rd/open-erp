#!/bin/sh
# Sprint 20 / BUG-313: resolve file-based secrets before the JVM starts.
#
# Compose mounts every secret read-only and passes `<NAME>_FILE` variables
# (Docker/Kubernetes convention). Quarkus only understands the value variables,
# so this entrypoint exports them here. It never prints a secret value.
#
# The installer writes secrets with mode 0600 owned by root (AC-S20-07), while
# the JVM runs as UID 10001. When started as root, this entrypoint stages the
# key files into a runtime directory owned by the service user and drops
# privileges before exec'ing Java.
set -eu

RUN_UID="${OPENERP_RUN_AS_UID:-10001}"
RUN_GID="${OPENERP_RUN_AS_GID:-10001}"
STAGE_DIR=/run/openerp

read_secret() {
  file="$1"
  if [ ! -f "$file" ]; then
    echo "openerp-entrypoint: SECRET_FILE_MISSING $file" >&2
    return 1
  fi
  # Command substitution strips only trailing newlines; Windows CRLF is removed.
  tr -d '\r' < "$file"
}

stage_secret() {
  source_path="$1"
  target_name="$2"
  if [ ! -f "$source_path" ]; then
    echo "openerp-entrypoint: SECRET_FILE_MISSING $source_path" >&2
    return 1
  fi
  install -d -m 0700 -o "$RUN_UID" -g "$RUN_GID" "$STAGE_DIR"
  install -m 0600 -o "$RUN_UID" -g "$RUN_GID" "$source_path" "$STAGE_DIR/$target_name"
  printf '%s' "$STAGE_DIR/$target_name"
}

# NAME in the value variable, FILE in the path variable.
TARGETS="
OPENERP_SECURITY_AES_KEY:OPENERP_SECURITY_AES_KEY_FILE
OPENERP_PLUGIN_FANOUT_TOKEN:OPENERP_PLUGIN_FANOUT_TOKEN_FILE
OPENERP_PLUGIN_MASTER_KEY:OPENERP_PLUGIN_MASTER_KEY_FILE
QUARKUS_DATASOURCE_PASSWORD:QUARKUS_DATASOURCE_PASSWORD_FILE
QUARKUS_DATASOURCE_READ_PASSWORD:QUARKUS_DATASOURCE_READ_PASSWORD_FILE
QUARKUS_REDIS_PASSWORD:QUARKUS_REDIS_PASSWORD_FILE
OPENERP_STORAGE_MINIO_ACCESS_KEY:OPENERP_STORAGE_MINIO_ACCESS_KEY_FILE
OPENERP_STORAGE_MINIO_SECRET_KEY:OPENERP_STORAGE_MINIO_SECRET_KEY_FILE
"

for entry in $TARGETS; do
  target=${entry%%:*}
  file_var=${entry##*:}
  eval "file=\${$file_var:-}"
  eval "current=\${$target:-}"
  if [ -n "$file" ] && [ -z "$current" ]; then
    value=$(read_secret "$file")
    export "$target=$value"
  fi
done

# JWT keys and first-run files are read by the JVM itself, so stage them into
# the service user's runtime directory instead of exporting their contents.
# Non-root starts skip staging and require readable mounts.
if [ "$(id -u)" = "0" ] && [ -n "${OPENERP_JWT_PRIVATE_KEY:-}" ]; then
  OPENERP_JWT_PRIVATE_KEY=$(stage_secret "$OPENERP_JWT_PRIVATE_KEY" jwt-private.pem)
  export OPENERP_JWT_PRIVATE_KEY
fi
if [ "$(id -u)" = "0" ] && [ -n "${OPENERP_JWT_PUBLIC_KEY:-}" ]; then
  OPENERP_JWT_PUBLIC_KEY=$(stage_secret "$OPENERP_JWT_PUBLIC_KEY" jwt-public.pem)
  export OPENERP_JWT_PUBLIC_KEY
fi
if [ "$(id -u)" = "0" ] && [ -n "${OPENERP_BOOTSTRAP_SECRET_FILE:-}" ]; then
  OPENERP_BOOTSTRAP_SECRET_FILE=$(stage_secret "$OPENERP_BOOTSTRAP_SECRET_FILE" bootstrap.secret)
  export OPENERP_BOOTSTRAP_SECRET_FILE
fi
if [ "$(id -u)" = "0" ] && [ -n "${OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE:-}" ]; then
  OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE=$(stage_secret "$OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE" admin-password)
  export OPENERP_BOOTSTRAP_ADMIN_PASSWORD_FILE
fi
if [ "$(id -u)" = "0" ] && [ -n "${OPENERP_SETUP_TOKEN_FILE:-}" ]; then
  OPENERP_SETUP_TOKEN_FILE=$(stage_secret "$OPENERP_SETUP_TOKEN_FILE" setup.token)
  export OPENERP_SETUP_TOKEN_FILE
fi

# Make the primary DB credentials visible to the read datasource and the plugin
# runtime when the compose file only supplies the file-based form.
if [ -z "${QUARKUS_DATASOURCE_READ_PASSWORD:-}" ] && [ -n "${QUARKUS_DATASOURCE_PASSWORD:-}" ]; then
  export QUARKUS_DATASOURCE_READ_PASSWORD="$QUARKUS_DATASOURCE_PASSWORD"
fi
if [ -z "${QUARKUS_DATASOURCE_READ_USERNAME:-}" ] && [ -n "${QUARKUS_DATASOURCE_USERNAME:-}" ]; then
  export QUARKUS_DATASOURCE_READ_USERNAME="$QUARKUS_DATASOURCE_USERNAME"
fi
if [ -z "${QUARKUS_DATASOURCE_READ_JDBC_URL:-}" ] && [ -n "${QUARKUS_DATASOURCE_JDBC_URL:-}" ]; then
  export QUARKUS_DATASOURCE_READ_JDBC_URL="$QUARKUS_DATASOURCE_JDBC_URL"
fi

# Build the Redis URL from the password file when compose did not pass a URL.
if [ -n "${QUARKUS_REDIS_PASSWORD:-}" ] && [ -z "${QUARKUS_REDIS_HOSTS:-}" ]; then
  export QUARKUS_REDIS_HOSTS="redis://:${QUARKUS_REDIS_PASSWORD}@redis:6379"
fi
if [ -n "${QUARKUS_REDIS_PASSWORD:-}" ] && [ -z "${OPENERP_PLUGIN_RUNTIME_REDIS_HOSTS:-}" ]; then
  export OPENERP_PLUGIN_RUNTIME_REDIS_HOSTS="redis://:${QUARKUS_REDIS_PASSWORD}@redis:6379"
fi

# Fail closed on the mandatory secrets in the on-prem prod profile (BUG-312).
if [ "${QUARKUS_PROFILE:-}" = "prod" ]; then
  missing=""
  [ -z "${QUARKUS_DATASOURCE_PASSWORD:-}" ] && missing="$missing QUARKUS_DATASOURCE_PASSWORD"
  [ -z "${OPENERP_SECURITY_AES_KEY:-}" ] && missing="$missing OPENERP_SECURITY_AES_KEY"
  [ -z "${OPENERP_PLUGIN_MASTER_KEY:-}" ] && missing="$missing OPENERP_PLUGIN_MASTER_KEY"
  [ -z "${OPENERP_JWT_PRIVATE_KEY:-}" ] && missing="$missing OPENERP_JWT_PRIVATE_KEY"
  [ -z "${OPENERP_JWT_PUBLIC_KEY:-}" ] && missing="$missing OPENERP_JWT_PUBLIC_KEY"
  if [ -n "$missing" ]; then
    echo "openerp-entrypoint: MANDATORY_SECRET_MISSING:$missing" >&2
    exit 78
  fi
fi

if [ "$(id -u)" = "0" ] && command -v setpriv >/dev/null 2>&1; then
  exec setpriv --reuid="$RUN_UID" --regid="$RUN_GID" --init-groups \
    java $JAVA_OPTS -jar /app/quarkus-run.jar
fi
exec java $JAVA_OPTS -jar /app/quarkus-run.jar
