# =====================================================================
# Sprint 21 / TASK-629 — Q13 End-to-End Harness (Real Core + PG16 + MinIO)
#
# Proves against REAL Core Backend container (openerp-s21-q13-core),
# REAL PostgreSQL 16.16 (openerp-postgres-primary), REAL MinIO (9000),
# and REAL Redis (openerp-redis):
#   1. Health Push (PUT /api/v1/internal/plugin-db/employee/health) ->
#      Platform aggregate UP -> stale_after expiry -> aggregate UNKNOWN.
#   2. Backup Run (two-phase DBA gate 503 -> SUSET APPLIED -> 200 pbk_*)
#      -> pg_dump --format=custom --schema=... --no-owner --no-privileges
#      -> D-19 TOC filter (0 api_*_v) -> MinIO upload (AWS SigV4)
#      -> Core /complete (real S3BackupArtifactStorage HEAD + SHA-256)
#      -> VERIFIED.
#   3. Restore Drill (mode=DRILL, pre-provisioned empty drill DB, NO
#      --clean, --role=<schema>_owner --schema=..., -L filtered TOC)
#      -> Core /complete -> VERIFIED, all objects owned by <schema>_owner,
#      DROP ROLE prs_* verified (0 remaining roles).
#   4. Production Restore (mode=RESTORE, Core drops api_employee_identity_v
#      before --clean --if-exists --single-transaction --exit-on-error)
#      -> Core /complete -> VERIFIED, original data restored, contract view
#      api_employee_identity_v reprovisioned (owner openerp_meta), ACL
#      re-granted, DROP ROLE prs_* verified (0 remaining roles).
#
# Never restarts or alters any of the 7 background infra containers.
# Never logs passwords or JWT secrets.
# =====================================================================
$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RepoRoot = (Resolve-Path (Join-Path $ScriptDir "..\..\..")).Path
$Helper = Join-Path $ScriptDir "s21_e2e_helper.mjs"
$PrivateKey = Join-Path $RepoRoot "src\backend\src\main\resources\privateKey.pem"
$BackendApp = Join-Path $RepoRoot "src\backend\target\quarkus-app"

if (-not (Test-Path (Join-Path $BackendApp "quarkus-run.jar"))) {
    throw "Core backend quarkus-app not found at $BackendApp. Run: mvn -f src/backend/pom.xml -DskipTests package"
}

$PgContainer = "openerp-postgres-primary"
$CoreContainer = "openerp-s21-q13-core"
$CoreHostPort = 18180
$CoreGrpcPort = 19190
$CoreBaseUrl = "http://127.0.0.1:$CoreHostPort"
$MinioHostEndpoint = "http://127.0.0.1:9000"
$MinioBucket = "openerp-plugin-backups"
$ProdDb = "openerp_s21_q13"
$DrillDb = "openerp_s21_q13_drill"
$TenantId = "aaaaaaaa-1111-4111-8111-000000000021"
$PlatformAdminId = "00000000-0000-4000-8000-000000000099"
$PluginKey = "employee"
$Schema = "tenant_aaaaaaaa_employee"
$OwnerRole = "${Schema}_owner"
$AppRole = "${Schema}_app"
$BackupRoleGroup = "${Schema}_backup"
$ReaderRole = "tenant_aaaaaaaa_reader"
$ConsumerAppRole = "tenant_aaaaaaaa_attendance_app"
$pdbRole = $null
$TempDir = Join-Path ([System.IO.Path]::GetTempPath()) ("s21-q13-" + [Guid]::NewGuid().ToString("N").Substring(0, 8))
New-Item -ItemType Directory -Path $TempDir -Force | Out-Null

$env:S3_ACCESS_KEY = if ($env:OPENERP_TEST_MINIO_ACCESS_KEY) { $env:OPENERP_TEST_MINIO_ACCESS_KEY } else { "openerp_minio_admin" }
$env:S3_SECRET_KEY = if ($env:OPENERP_TEST_MINIO_SECRET_KEY) { $env:OPENERP_TEST_MINIO_SECRET_KEY } else { "openerp_minio_password" }
$env:S3_REGION = "us-east-1"

$UploadedKeys = New-Object System.Collections.Generic.List[string]

function Invoke-Psql {
    param([string]$Db, [string]$Sql)
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $out = $Sql | docker exec -i $PgContainer psql -U openerp -d $Db -v ON_ERROR_STOP=1 -At 2>&1
        $rc = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $prev
    }
    if ($rc -ne 0) {
        throw "psql failed on ${Db}: $out"
    }
    $lines = @($out | Where-Object { $_ -is [string] -or ($_ -isnot [System.Management.Automation.ErrorRecord]) })
    return ($lines -join "`n").Trim()
}

function Invoke-DockerQuiet {
    param([string[]]$DockerArgs)
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $out = & docker @DockerArgs 2>&1
        return @{ ExitCode = $LASTEXITCODE; Output = ($out -join "`n") }
    } finally {
        $ErrorActionPreference = $prev
    }
}

function Invoke-JsonApi {
    param(
        [string]$Method,
        [string]$Url,
        [hashtable]$Headers = @{},
        [object]$Body = $null
    )
    $params = @{
        Method      = $Method
        Uri         = $Url
        Headers     = $Headers
        ContentType = "application/json"
        TimeoutSec  = 30
    }
    if ($null -ne $Body) {
        $params.Body = ($Body | ConvertTo-Json -Depth 10 -Compress)
    }
    try {
        $resp = Invoke-WebRequest @params -UseBasicParsing
        return @{ Status = [int]$resp.StatusCode; Json = ($resp.Content | ConvertFrom-Json); Raw = $resp.Content }
    } catch [System.Net.WebException] {
        $httpResp = $_.Exception.Response
        if ($null -eq $httpResp) { throw }
        $raw = ""
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) {
            $raw = $_.ErrorDetails.Message
        } else {
            $stream = $httpResp.GetResponseStream()
            if ($null -ne $stream) {
                if ($stream.CanSeek) { $stream.Position = 0 }
                $reader = New-Object System.IO.StreamReader($stream)
                $raw = $reader.ReadToEnd()
            }
        }
        $parsed = $null
        try { if ($raw) { $parsed = $raw | ConvertFrom-Json } } catch {}
        return @{ Status = [int]$httpResp.StatusCode; Json = $parsed; Raw = $raw }
    }
}

function Assert-True {
    param([bool]$Condition, [string]$Message, [string]$Detail = "")
    if (-not $Condition) {
        if ($Detail) { Write-Output "  [FAIL-DETAIL] $Detail" }
        throw "ASSERTION FAILED: $Message"
    }
    Write-Output "  [PASS] $Message"
}

function Filter-TocFile {
    param([string[]]$Lines, [string]$TargetSchema, [bool]$StripSchema)
    $kept = New-Object System.Collections.Generic.List[string]
    $excluded = New-Object System.Collections.Generic.List[string]
    foreach ($line in $Lines) {
        $trim = $line.Trim()
        if ([string]::IsNullOrEmpty($trim) -or $trim.StartsWith(";")) {
            $kept.Add($line)
            continue
        }
        if ($StripSchema -and ($trim -match "\bSCHEMA\s+-\s+$TargetSchema\b")) {
            continue
        }
        if ($trim -match "\bapi_[a-z0-9_]+_v\b") {
            $excluded.Add($trim)
            continue
        }
        $kept.Add($line)
    }
    return @{ Kept = $kept; Excluded = $excluded }
}

$Result = "FAIL"
try {
    Write-Output "=============================================================="
    Write-Output "Sprint 21 / TASK-629 — Q13 Backup/Restore/Health E2E Harness"
    Write-Output "=============================================================="

    # 1. Bootstrap DBA prerequisite roles & disposable databases
    Write-Output "--- Step 1: Provision disposable production + drill DBs"
    $initSql = Get-Content (Join-Path $RepoRoot "docker\postgres\init\04-create-plugin-db-roles.sql") -Raw
    Invoke-Psql "postgres" $initSql | Out-Null

    Invoke-Psql "postgres" "DROP DATABASE IF EXISTS $ProdDb WITH (FORCE);" | Out-Null
    Invoke-Psql "postgres" "DROP DATABASE IF EXISTS $DrillDb WITH (FORCE);" | Out-Null
    Invoke-Psql "postgres" "DO `$`$ DECLARE r text; BEGIN FOR r IN SELECT rolname FROM pg_roles WHERE rolname ~ '^(pdb|pbk|prs)_aaaaaaaa_' LOOP EXECUTE 'DROP ROLE IF EXISTS ' || quote_ident(r); END LOOP; END `$`$;" | Out-Null
    Invoke-Psql "postgres" "CREATE DATABASE $ProdDb OWNER openerp;" | Out-Null
    Invoke-Psql "postgres" "CREATE DATABASE $DrillDb OWNER openerp;" | Out-Null
    Invoke-Psql "postgres" "REVOKE CREATE, CONNECT ON DATABASE $ProdDb FROM PUBLIC; GRANT CONNECT ON DATABASE $ProdDb TO openerp, openerp_provisioner; GRANT CONNECT ON DATABASE $ProdDb TO openerp_control WITH GRANT OPTION;" | Out-Null
    Invoke-Psql "postgres" "REVOKE CREATE, CONNECT ON DATABASE $DrillDb FROM PUBLIC; GRANT CONNECT ON DATABASE $DrillDb TO openerp, openerp_provisioner; GRANT CONNECT ON DATABASE $DrillDb TO openerp_control WITH GRANT OPTION;" | Out-Null

    # 2. Start REAL Core container against disposable DB + real MinIO + real Redis
    Write-Output "--- Step 2: Start Core container ($CoreContainer on port $CoreHostPort, gRPC $CoreGrpcPort)"
    Invoke-DockerQuiet @("rm", "-f", $CoreContainer) | Out-Null
    $BackendMount = ($BackendApp -replace "\\", "/") + ":/app/quarkus-app:ro"
    $runRes = Invoke-DockerQuiet @(
        "run", "-d", "--name", $CoreContainer, "--network", "openerp-net", "--memory=1024m",
        "-p", "${CoreHostPort}:8080",
        "-v", $BackendMount,
        "-e", "QUARKUS_PROFILE=dev",
        "-e", "QUARKUS_HTTP_PORT=8080",
        "-e", "QUARKUS_GRPC_SERVER_PORT=$CoreGrpcPort",
        "-e", "QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres-primary:5432/$ProdDb",
        "-e", "QUARKUS_DATASOURCE_USERNAME=openerp",
        "-e", "QUARKUS_DATASOURCE_PASSWORD=openerp_dev_password",
        "-e", "QUARKUS_FLYWAY_MIGRATE_AT_START=true",
        "-e", "QUARKUS_REDIS_HOSTS=redis://:openerp_redis_password@redis:6379",
        "-e", "OPENERP_OUTBOX_ENABLED=false",
        "-e", "OPENERP_PLUGIN_DB_DIRECT_ENABLED=true",
        "-e", "OPENERP_PLUGIN_DB_ENDPOINT_HOST=postgres-primary",
        "-e", "OPENERP_PLUGIN_DB_ENDPOINT_PORT=5432",
        "-e", "OPENERP_PLUGIN_DB_ENDPOINT_SSLMODE=disable",
        "-e", "OPENERP_PLUGIN_DB_BACKUP_ROOT=/tmp/openerp-q13-backups",
        "-e", "OPENERP_PLUGIN_DB_BACKUP_S3_ENDPOINT=http://minio:9000",
        "-e", "OPENERP_PLUGIN_DB_BACKUP_S3_REGION=us-east-1",
        "-e", "OPENERP_PLUGIN_DB_BACKUP_S3_BUCKET=$MinioBucket",
        "-e", "OPENERP_PLUGIN_DB_BACKUP_S3_ACCESS_KEY=$($env:S3_ACCESS_KEY)",
        "-e", "OPENERP_PLUGIN_DB_BACKUP_S3_SECRET_KEY=$($env:S3_SECRET_KEY)",
        "-e", "OPENERP_PLUGIN_DB_BACKUP_S3_PATH_STYLE=true",
        "-e", "OPENERP_PLUGIN_DB_RESTORE_DRILL_DATABASE=$DrillDb",
        "-e", "OPENERP_PLUGIN_DB_CREDENTIAL_EXPIRE_JOB_ENABLED=false",
        "-e", "OPENERP_CROSS_PLUGIN_WRITE_RETRY_ENABLED=false",
        "-e", "OPENERP_CROSS_PLUGIN_WRITE_ACK_TIMEOUT_ENABLED=false",
        "eclipse-temurin:21-jre-alpine", "java", "-Xmx768m", "-jar", "/app/quarkus-app/quarkus-run.jar"
    )
    if ($runRes.ExitCode -ne 0) { throw "Failed to start ${CoreContainer}: $($runRes.Output)" }

    # Windows + Docker Desktop reads the read-only quarkus-app bind mount slowly,
    # so a cold Quarkus boot can take several minutes (observed >120s). Wait up to
    # 10 minutes before declaring the container unhealthy.
    $ready = $false
    for ($i = 0; $i -lt 300; $i++) {
        Start-Sleep -Seconds 2
        try {
            $h = Invoke-WebRequest -Uri "$CoreBaseUrl/q/health/live" -UseBasicParsing -TimeoutSec 3
            if ($h.StatusCode -eq 200) { $ready = $true; break }
        } catch {}
    }
    if (-not $ready) {
        $logs = (Invoke-DockerQuiet @("logs", "--tail", "60", $CoreContainer)).Output
        throw "Core container did not become live in time:`n$logs"
    }
    Write-Output "  [PASS] Core container live + Flyway migrations applied"

    # 3. Seed tenant, active plugin, policy (MINIO), active key, schema + owner + contract view + drill schema
    Write-Output "--- Step 3: Seed tenant, plugin, MINIO policy, schema + contract view api_employee_identity_v"
    $SeedSql = @"
DO `$`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '$OwnerRole') THEN CREATE ROLE $OwnerRole NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '$AppRole') THEN CREATE ROLE $AppRole NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '$BackupRoleGroup') THEN CREATE ROLE $BackupRoleGroup NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '$ReaderRole') THEN CREATE ROLE $ReaderRole NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '$ConsumerAppRole') THEN CREATE ROLE $ConsumerAppRole NOLOGIN; END IF;
END `$`$;
GRANT openerp_control TO openerp WITH INHERIT FALSE, SET TRUE;
GRANT openerp_verifier TO openerp WITH INHERIT FALSE, SET TRUE;
GRANT openerp_migrator TO openerp WITH INHERIT FALSE, SET TRUE;
GRANT $OwnerRole TO openerp_control WITH ADMIN OPTION;
GRANT $BackupRoleGroup TO openerp_control WITH ADMIN OPTION;
GRANT $AppRole TO openerp_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT $ReaderRole TO openerp_control WITH ADMIN TRUE, INHERIT FALSE, SET FALSE;
GRANT $OwnerRole TO openerp_migrator;

INSERT INTO tenants (id, name, slug, status)
VALUES ('$TenantId', 'Q13 E2E Tenant', 'q13-e2e-tenant', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, email, status)
VALUES ('$PlatformAdminId', 'q13-admin@openerp.local', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_super_admins (user_id, role, is_active, status, must_change_password, two_factor_required)
VALUES ('$PlatformAdminId', 'SUPER_ADMIN', true, 'ACTIVE', false, false)
ON CONFLICT DO NOTHING;

INSERT INTO plugin_catalog (id, plugin_key, name_key, description_key, visibility, catalog_status)
VALUES ('11111111-2222-4333-8444-555555555501', '$PluginKey', 'plugin.employee.name', 'plugin.employee.desc', 'PLATFORM', 'ACTIVE')
ON CONFLICT (plugin_key) DO NOTHING;

INSERT INTO tenant_plugins (id, tenant_id, catalog_id, plugin_key, status, installed_version, storage_schema, data_access_mode)
VALUES (
    gen_random_uuid(),
    '$TenantId',
    (SELECT id FROM plugin_catalog WHERE plugin_key = '$PluginKey'),
    '$PluginKey',
    'ACTIVE',
    '1.2.2',
    '$Schema',
    'DIRECT'
)
ON CONFLICT (tenant_id, plugin_key) DO UPDATE SET status = 'ACTIVE', storage_schema = '$Schema', data_access_mode = 'DIRECT';

SELECT set_config('app.current_tenant_id', '$TenantId', false);
INSERT INTO core_meta.plugin_db_policy (
    tenant_id, plugin_key, backup_enabled, backup_provider, backup_key_id
) VALUES (
    '$TenantId', '$PluginKey', true, 'MINIO', 's21-q13-key-v1'
) ON CONFLICT DO NOTHING;

INSERT INTO core_meta.plugin_db_backup_key (
    key_id, tenant_id, plugin_key, encryption, kms_ref, status, created_by
) VALUES (
    's21-q13-key-v1', '$TenantId', '$PluginKey', 'AGE_X25519', 'kms://s21/q13-key-v1', 'ACTIVE', 'q13-e2e'
) ON CONFLICT (key_id) DO UPDATE SET status = 'ACTIVE';

INSERT INTO core_meta.plugin_cross_plugin_grant (
    id, tenant_id, producer_plugin, consumer_plugin, contract_name, contract_version, view_name, columns, status, granted_by
) VALUES (
    gen_random_uuid(), '$TenantId', '$PluginKey', 'attendance', 'employee.identity', '1.0',
    'api_employee_identity_v',
    '["employee_id","employee_code","full_name","user_id","status","employee_type","exit_date","updated_at"]'::jsonb,
    'ACTIVE', 'q13-e2e'
) ON CONFLICT DO NOTHING;

CREATE SCHEMA $Schema AUTHORIZATION $OwnerRole;
REVOKE CREATE ON SCHEMA $Schema FROM PUBLIC;
GRANT USAGE ON SCHEMA $Schema TO $AppRole, $BackupRoleGroup, openerp_meta, $ConsumerAppRole;
SET ROLE $OwnerRole;
CREATE TABLE $Schema.plg_employee_profiles (
    id uuid PRIMARY KEY,
    tenant_id uuid NOT NULL,
    employee_code text NOT NULL,
    full_name text NOT NULL,
    user_id uuid,
    status text NOT NULL DEFAULT 'ACTIVE',
    employee_type text NOT NULL DEFAULT 'FULL_TIME',
    exit_date date,
    updated_at timestamptz NOT NULL DEFAULT now()
);
INSERT INTO $Schema.plg_employee_profiles (id, tenant_id, employee_code, full_name) VALUES
    ('11111111-1111-4111-8111-000000000001', '$TenantId', 'EMP-Q13-01', 'Nguyen Van Alpha'),
    ('11111111-1111-4111-8111-000000000002', '$TenantId', 'EMP-Q13-02', 'Tran Thi Beta');
GRANT SELECT ON ALL TABLES IN SCHEMA $Schema TO $BackupRoleGroup, openerp_meta;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA $Schema TO $AppRole;
RESET ROLE;

GRANT CREATE ON SCHEMA $Schema TO openerp_meta;
SET ROLE openerp_meta;
CREATE VIEW $Schema.api_employee_identity_v WITH (security_barrier = true) AS
SELECT id AS employee_id, employee_code, full_name, user_id, status, employee_type, exit_date, updated_at
  FROM $Schema.plg_employee_profiles
 WHERE tenant_id = public.op_plugin_tenant();
GRANT SELECT ON $Schema.api_employee_identity_v TO $ConsumerAppRole;
RESET ROLE;
REVOKE CREATE ON SCHEMA $Schema FROM openerp_meta;
"@
    Invoke-Psql $ProdDb $SeedSql | Out-Null

    # Pre-provision empty schema in Drill DB (M-06)
    $DrillSeedSql = @"
CREATE SCHEMA $Schema AUTHORIZATION $OwnerRole;
REVOKE CREATE ON SCHEMA $Schema FROM PUBLIC;
GRANT USAGE ON SCHEMA $Schema TO $AppRole, openerp_meta;
"@
    Invoke-Psql $DrillDb $DrillSeedSql | Out-Null
    Write-Output "  [PASS] Production + Drill schemas & contract view api_employee_identity_v provisioned"

    # Mint real RS256 tokens (kept in memory only, never logged)
    $PlatformSessionId = "s21-q13-sess-" + [Guid]::NewGuid().ToString("N").Substring(0, 8)
    $sessionJson = (@{ sessionId = $PlatformSessionId; userId = $PlatformAdminId } | ConvertTo-Json -Compress)
    $prevEap = $ErrorActionPreference; $ErrorActionPreference = "Continue"
    $sessionJson | docker exec -i openerp-redis redis-cli -a openerp_redis_password -x SETEX "session:$PlatformSessionId" 600 2>&1 | Out-Null
    $ErrorActionPreference = $prevEap

    $ServiceJwt = (node $Helper jwt-service $PrivateKey $TenantId $PluginKey "plugin-db").Trim()
    $PlatformJwt = (node $Helper jwt-platform $PrivateKey $PlatformAdminId "q13-admin@openerp.local" "SUPER_ADMIN" $PlatformSessionId).Trim()
    $SvcHeaders = @{ Authorization = "Bearer $ServiceJwt"; "X-Plugin-Service-Token" = $ServiceJwt }
    $PlatHeaders = @{ Authorization = "Bearer $PlatformJwt" }

    # 4. Health Push E2E (UP -> stale -> UNKNOWN)
    Write-Output "--- Step 4: Health Push E2E (UP -> stale UNKNOWN)"
    $nowIso = [DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ")
    $healthBody = @{
        status       = "UP"
        mode         = "DIRECT"
        db_reachable = $true
        pool_active  = 1
        pool_max     = 5
        checked_at   = $nowIso
    }
    $healthResp = Invoke-JsonApi -Method "PUT" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/health" `
        -Headers $SvcHeaders -Body $healthBody
    Assert-True ($healthResp.Status -eq 200 -and $healthResp.Json.code -eq "PLUGIN_DB_HEALTH_RECORDED") `
        "PUT /health returned 200 PLUGIN_DB_HEALTH_RECORDED" "status=$($healthResp.Status) body=$($healthResp.Raw)"

    $platHealthUp = Invoke-JsonApi -Method "GET" `
        -Url "$CoreBaseUrl/api/v1/platform/plugins/$PluginKey/db-health?tenant_id=$TenantId" `
        -Headers $PlatHeaders
    Assert-True ($platHealthUp.Status -eq 200 -and $platHealthUp.Json.data.items[0].status -eq "UP" -and $platHealthUp.Json.data.items[0].stale -eq $false) `
        "Platform /db-health aggregates fresh plugin report as UP (stale=false)" "status=$($platHealthUp.Status) body=$($platHealthUp.Raw)"

    Invoke-Psql $ProdDb "SELECT set_config('app.current_tenant_id', '$TenantId', false); UPDATE core_meta.plugin_db_health SET stale_after = now() - interval '5 minutes' WHERE tenant_id = '$TenantId' AND plugin_key = '$PluginKey';" | Out-Null
    $platHealthStale = Invoke-JsonApi -Method "GET" `
        -Url "$CoreBaseUrl/api/v1/platform/plugins/$PluginKey/db-health?tenant_id=$TenantId" `
        -Headers $PlatHeaders
    Assert-True ($platHealthStale.Status -eq 200 -and $platHealthStale.Json.data.items[0].status -eq "UNKNOWN" -and $platHealthStale.Json.data.items[0].stale -eq $true) `
        "Platform /db-health marks expired report UNKNOWN (stale=true)" "status=$($platHealthStale.Status) body=$($platHealthStale.Raw)"

    # 4b. Issue and activate initial runtime pdb_* credential so production restore can reissue cleanly
    $c1 = Invoke-JsonApi -Method "POST" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/connections" `
        -Headers $SvcHeaders -Body @{ contract_version = "1.0"; purpose = "READ_WRITE" }
    Assert-True ($c1.Status -eq 503 -and $c1.Json.code -eq "PLUGIN_DB_LOG_SETTINGS_PENDING") `
        "Phase-1 connections fails closed 503 PLUGIN_DB_LOG_SETTINGS_PENDING (DBA gate)" "status=$($c1.Status) body=$($c1.Raw)"

    $pdbRoleRaw = Invoke-Psql $ProdDb "SELECT set_config('app.current_tenant_id', '$TenantId', false); SELECT role_name FROM core_meta.plugin_db_role_binding WHERE tenant_id = '$TenantId' AND plugin_key = '$PluginKey' AND status = 'PENDING' ORDER BY created_at DESC LIMIT 1;"
    $pdbRole = (($pdbRoleRaw -split "`r?`n") | Where-Object { $_ -match "^pdb_" } | Select-Object -Last 1).Trim()
    Assert-True ($pdbRole.StartsWith("pdb_")) "Core created pending pdb_* role ($pdbRole)" "raw=$pdbRoleRaw"

    Invoke-Psql $ProdDb @"
ALTER ROLE $pdbRole SET log_statement = 'all';
ALTER ROLE $pdbRole SET log_parameter_max_length = 0;
ALTER ROLE $pdbRole SET log_min_duration_statement = -1;
SELECT set_config('app.current_tenant_id', '$TenantId', false);
UPDATE core_meta.plugin_db_role_binding SET settings_status = 'APPLIED', settings_applied_at = now() WHERE role_name = '$pdbRole';
"@ | Out-Null

    $c2 = Invoke-JsonApi -Method "POST" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/connections" `
        -Headers $SvcHeaders -Body @{ contract_version = "1.0"; purpose = "READ_WRITE" }
    Assert-True ($c2.Status -eq 200 -and $c2.Json.data.role -eq $pdbRole) `
        "Phase-2 connections activated pdb_* runtime credential ($pdbRole)" "status=$($c2.Status) role=$($c2.Json.data.role)"

    # 5. Backup -> MinIO -> Verify Proof E2E
    Write-Output "--- Step 5: Backup -> D-19 TOC filter -> MinIO upload -> Core M-07 Verify"
    $b1 = Invoke-JsonApi -Method "POST" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/backup-runs" `
        -Headers $SvcHeaders -Body @{ contract_version = "1.0"; reason = "Q13_E2E" }
    Assert-True ($b1.Status -eq 503 -and $b1.Json.code -eq "PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE") `
        "Phase-1 backup-runs fails closed 503 PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE (DBA gate)" "status=$($b1.Status) body=$($b1.Raw)"

    $pbkRoleRaw = Invoke-Psql $ProdDb "SELECT set_config('app.current_tenant_id', '$TenantId', false); SELECT role_name FROM core_meta.plugin_db_role_binding WHERE tenant_id = '$TenantId' AND plugin_key = '$PluginKey' AND status = 'PENDING' ORDER BY created_at DESC LIMIT 1;"
    $pbkRole = (($pbkRoleRaw -split "`r?`n") | Where-Object { $_ -match "^pbk_" } | Select-Object -Last 1).Trim()
    Assert-True ($pbkRole.StartsWith("pbk_")) "Core created pending pbk_* role ($pbkRole)" "raw=$pbkRoleRaw"

    # Apply SUSET settings as DBA (matching PluginDbSettingsGate)
    Invoke-Psql $ProdDb @"
ALTER ROLE $pbkRole SET log_statement = 'all';
ALTER ROLE $pbkRole SET log_parameter_max_length = 0;
ALTER ROLE $pbkRole SET log_min_duration_statement = -1;
SELECT set_config('app.current_tenant_id', '$TenantId', false);
UPDATE core_meta.plugin_db_role_binding SET settings_status = 'APPLIED', settings_applied_at = now() WHERE role_name = '$pbkRole';
"@ | Out-Null

    $b2 = Invoke-JsonApi -Method "POST" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/backup-runs" `
        -Headers $SvcHeaders -Body @{ contract_version = "1.0"; reason = "Q13_E2E" }
    Assert-True ($b2.Status -eq 200 -and $b2.Json.code -eq "PLUGIN_DB_BACKUP_RUN_STARTED") `
        "Phase-2 backup-runs returned 200 PLUGIN_DB_BACKUP_RUN_STARTED"

    $backupId = $b2.Json.data.backup_id
    $locationUri = $b2.Json.data.storage.location_uri
    $fingerprint = $b2.Json.data.schema_fingerprint
    $pbkUser = $b2.Json.data.connection.username
    $pbkPass = $b2.Json.data.connection.password
    Assert-True ($locationUri.StartsWith("minio://$MinioBucket/") -or $locationUri.StartsWith("s3://$MinioBucket/")) `
        "Core issued MinIO/S3 location URI ($locationUri)"

    $DumpFile = Join-Path $TempDir "backup.dump"
    $env:PGPASSWORD = $pbkPass
    try {
        # Run pg_dump as pbk_* via env PGPASSWORD (never in argv or logs)
        $psi = New-Object System.Diagnostics.ProcessStartInfo
        $psi.FileName = "docker"
        $psi.Arguments = "exec -e PGPASSWORD $PgContainer pg_dump --format=custom --schema=$Schema --exclude-table=$Schema.api_*_v --no-owner --no-privileges --compress=zstd -h 127.0.0.1 -p 5432 -U $pbkUser -d $ProdDb"
        $psi.RedirectStandardOutput = $true
        $psi.RedirectStandardError = $true
        $psi.UseShellExecute = $false
        $proc = [System.Diagnostics.Process]::Start($psi)
        $fs = [System.IO.File]::Create($DumpFile)
        $proc.StandardOutput.BaseStream.CopyTo($fs)
        $fs.Close()
        $errTxt = $proc.StandardError.ReadToEnd()
        $proc.WaitForExit()
        if ($proc.ExitCode -ne 0) { throw "pg_dump failed rc=$($proc.ExitCode): $errTxt" }
    } finally {
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
    }

    # Inspect TOC + apply D-19 filter
    $tocPsi = New-Object System.Diagnostics.ProcessStartInfo
    $tocPsi.FileName = "docker"
    $tocPsi.Arguments = "exec -i $PgContainer pg_restore --list"
    $tocPsi.RedirectStandardInput = $true
    $tocPsi.RedirectStandardOutput = $true
    $tocPsi.RedirectStandardError = $true
    $tocPsi.UseShellExecute = $false
    $tocProc = [System.Diagnostics.Process]::Start($tocPsi)
    $dumpBytes = [System.IO.File]::ReadAllBytes($DumpFile)
    $tocProc.StandardInput.BaseStream.Write($dumpBytes, 0, $dumpBytes.Length)
    $tocProc.StandardInput.Close()
    $rawTocText = $tocProc.StandardOutput.ReadToEnd()
    $tocProc.WaitForExit()
    Assert-True ($tocProc.ExitCode -eq 0) "pg_restore --list succeeded on real PG 16.16 dump"

    $tocFiltered = Filter-TocFile -Lines ($rawTocText -split "`r?`n") -TargetSchema $Schema -StripSchema $true
    Assert-True (($tocFiltered.Kept | Where-Object { -not $_.Trim().StartsWith(";") -and $_ -match "api_.*_v" }).Count -eq 0) `
        "D-19 filtered TOC contains 0 api_*_v contract view entries"
    $FilteredTocFile = Join-Path $TempDir "toc.filtered.list"
    [System.IO.File]::WriteAllText($FilteredTocFile, (($tocFiltered.Kept -join "`n") + "`n"), [System.Text.UTF8Encoding]::new($false))

    $artifactSha = (node $Helper sha256 $DumpFile).Trim()
    $artifactSize = (Get-Item $DumpFile).Length
    $takenAt = [DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ")
    $ManifestFile = Join-Path $TempDir "manifest.json"
    $manifestObj = @{
        contract_version  = "1.0"
        backup_id         = $backupId
        tenant_id         = $TenantId
        plugin_key        = $PluginKey
        schema            = $Schema
        format            = "PG_DUMP_CUSTOM"
        compression       = "ZSTD"
        encryption        = "AGE_X25519"
        key_id            = "s21-q13-key-v1"
        taken_at          = $takenAt
        schema_fingerprint = $fingerprint
        artifact_sha256   = $artifactSha
        artifact_size_bytes = $artifactSize
        table_count       = 1
        tool              = "pg_dump"
        tool_version      = "16.16"
        pg_version        = "16.16"
        toc_filtered      = $true
    }
    [System.IO.File]::WriteAllText($ManifestFile, ($manifestObj | ConvertTo-Json -Depth 5), [System.Text.UTF8Encoding]::new($false))
    $manifestSha = (node $Helper sha256 $ManifestFile).Trim()

    # Upload backup.dump + manifest.json to REAL MinIO
    $prefix = ($locationUri -replace "^(minio|s3)://$MinioBucket/", "").Trim("/")
    $dumpKey = "$prefix/backup.dump"
    $manifestKey = "$prefix/manifest.json"
    node $Helper s3-ensure-bucket $MinioHostEndpoint $MinioBucket | Out-Null
    node $Helper s3-put $MinioHostEndpoint $MinioBucket $dumpKey $DumpFile | Out-Null
    node $Helper s3-put $MinioHostEndpoint $MinioBucket $manifestKey $ManifestFile | Out-Null
    $UploadedKeys.Add($dumpKey)
    $UploadedKeys.Add($manifestKey)
    Write-Output "  [PASS] Uploaded backup.dump ($artifactSize bytes) + manifest.json to real MinIO"

    # Complete backup on Core -> real S3BackupArtifactStorage HEAD + SHA-256 recompute -> VERIFIED
    $completeResp = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/backup-runs/$backupId/complete" `
        -Headers $SvcHeaders -Body @{
            artifact_sha256     = $artifactSha
            manifest_sha256     = $manifestSha
            artifact_size_bytes = $artifactSize
            taken_at            = $takenAt
            schema_fingerprint  = $fingerprint
            table_count         = 1
            tool                = "pg_dump"
            tool_version        = "16.16"
            pg_version          = "16.16"
        }
    Assert-True ($completeResp.Status -eq 200 -and $completeResp.Json.data.status -eq "VERIFIED") `
        "Core M-07 verifier verified MinIO artifact + manifest and marked backup VERIFIED"

    # 6. Restore Drill E2E (M-06: NO --clean, pre-provisioned empty drill DB)
    Write-Output "--- Step 6: Restore Drill E2E (MinIO -> pre-provisioned drill DB)"
    $rd1 = Invoke-JsonApi -Method "POST" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/restore-runs" `
        -Headers $SvcHeaders -Body @{ backup_id = $backupId; mode = "DRILL"; reason = "Q13_DRILL" }
    Assert-True ($rd1.Status -eq 503 -and $rd1.Json.code -eq "PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE") `
        "Phase-1 DRILL restore-runs fails closed 503 (DBA gate)"

    $prsDrillRoleRaw = Invoke-Psql $ProdDb "SELECT set_config('app.current_tenant_id', '$TenantId', false); SELECT role_name FROM core_meta.plugin_db_role_binding WHERE tenant_id = '$TenantId' AND plugin_key = '$PluginKey' AND status = 'PENDING' ORDER BY created_at DESC LIMIT 1;"
    $prsDrillRole = (($prsDrillRoleRaw -split "`r?`n") | Where-Object { $_ -match "^prs_" } | Select-Object -Last 1).Trim()
    Invoke-Psql $ProdDb @"
ALTER ROLE $prsDrillRole SET log_statement = 'all';
ALTER ROLE $prsDrillRole SET log_parameter_max_length = 0;
ALTER ROLE $prsDrillRole SET log_min_duration_statement = -1;
SELECT set_config('app.current_tenant_id', '$TenantId', false);
UPDATE core_meta.plugin_db_role_binding SET settings_status = 'APPLIED', settings_applied_at = now() WHERE role_name = '$prsDrillRole';
"@ | Out-Null

    $rd2 = Invoke-JsonApi -Method "POST" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/restore-runs" `
        -Headers $SvcHeaders -Body @{ backup_id = $backupId; mode = "DRILL"; reason = "Q13_DRILL" }
    Assert-True ($rd2.Status -eq 200 -and $rd2.Json.data.restore_strategy -eq "DRILL_EMPTY_SCHEMA") `
        "Phase-2 DRILL restore-runs returned 200 DRILL_EMPTY_SCHEMA"

    $drillRunId = $rd2.Json.data.restore_run_id
    $prsDrillPass = $rd2.Json.data.connection.password
    $DownloadedDump = Join-Path $TempDir "downloaded.dump"
    $downloadedSha = (node $Helper s3-get $MinioHostEndpoint $MinioBucket $dumpKey $DownloadedDump).Trim()
    Assert-True ($downloadedSha -eq $artifactSha) "Downloaded MinIO artifact SHA-256 matches proof"

    $containerToc = "/tmp/s21_q13_toc.list"
    Get-Content $FilteredTocFile -Raw | docker exec -i $PgContainer sh -c "cat > $containerToc"
    $env:PGPASSWORD = $prsDrillPass
    try {
        $psi = New-Object System.Diagnostics.ProcessStartInfo
        $psi.FileName = "docker"
        $psi.Arguments = "exec -i -e PGPASSWORD $PgContainer pg_restore --no-owner --no-privileges --role=$OwnerRole --schema=$Schema -j 1 --exit-on-error -L $containerToc -h 127.0.0.1 -p 5432 -U $prsDrillRole -d $DrillDb"
        $psi.RedirectStandardInput = $true
        $psi.RedirectStandardError = $true
        $psi.UseShellExecute = $false
        $proc = [System.Diagnostics.Process]::Start($psi)
        $bytes = [System.IO.File]::ReadAllBytes($DownloadedDump)
        $proc.StandardInput.BaseStream.Write($bytes, 0, $bytes.Length)
        $proc.StandardInput.Close()
        $errTxt = $proc.StandardError.ReadToEnd()
        $proc.WaitForExit()
        if ($proc.ExitCode -ne 0) { throw "DRILL pg_restore failed rc=$($proc.ExitCode): $errTxt" }
    } finally {
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
    }

    $rdComplete = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/restore-runs/$drillRunId/complete" `
        -Headers $SvcHeaders -Body @{
            status                   = "SUCCEEDED"
            restored_at              = [DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ")
            schema_fingerprint_after = $fingerprint
            table_count              = 1
        }
    Assert-True ($rdComplete.Status -eq 200 -and $rdComplete.Json.data.status -eq "VERIFIED" -and $rdComplete.Json.data.credential_reissued -eq $false) `
        "DRILL restore complete -> Core VERIFIED (credential_reissued=false)"
    $drillRows = [int](Invoke-Psql $DrillDb "SELECT count(*) FROM $Schema.plg_employee_profiles;")
    $drillOwner = Invoke-Psql $DrillDb "SELECT pg_get_userbyid(relowner) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='$Schema' AND c.relname='plg_employee_profiles';"
    $prsDrillRemaining = [int](Invoke-Psql "postgres" "SELECT count(*) FROM pg_roles WHERE rolname='$prsDrillRole';")
    Assert-True ($drillRows -eq 2 -and $drillOwner -eq $OwnerRole -and $prsDrillRemaining -eq 0) `
        "DRILL DB verified: rows=$drillRows, owner=$drillOwner, DROP ROLE $prsDrillRole confirmed (remaining=$prsDrillRemaining)"

    # 7. Production Restore E2E (M-06: Core drops api_employee_identity_v -> --clean --if-exists --single-transaction -> Core reprovisions view + ACL + DROP ROLE prs_*)
    Write-Output "--- Step 7: Production Restore E2E (contract view drop/reprovision + data rollback)"
    Invoke-Psql $ProdDb "DELETE FROM $Schema.plg_employee_profiles WHERE employee_code = 'EMP-Q13-02'; INSERT INTO $Schema.plg_employee_profiles (id, tenant_id, employee_code, full_name) VALUES ('11111111-1111-4111-8111-000000000999', '$TenantId', 'EMP-CORRUPTED', 'Corrupted Row');" | Out-Null

    $rp1 = Invoke-JsonApi -Method "POST" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/restore-runs" `
        -Headers $SvcHeaders -Body @{ backup_id = $backupId; mode = "RESTORE"; reason = "Q13_PROD_RESTORE" }
    Assert-True ($rp1.Status -eq 503 -and $rp1.Json.code -eq "PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE") `
        "Phase-1 PRODUCTION restore-runs fails closed 503 (DBA gate)"

    $prsProdRoleRaw = Invoke-Psql $ProdDb "SELECT set_config('app.current_tenant_id', '$TenantId', false); SELECT role_name FROM core_meta.plugin_db_role_binding WHERE tenant_id = '$TenantId' AND plugin_key = '$PluginKey' AND status = 'PENDING' ORDER BY created_at DESC LIMIT 1;"
    $prsProdRole = (($prsProdRoleRaw -split "`r?`n") | Where-Object { $_ -match "^prs_" } | Select-Object -Last 1).Trim()
    Invoke-Psql $ProdDb @"
ALTER ROLE $prsProdRole SET log_statement = 'all';
ALTER ROLE $prsProdRole SET log_parameter_max_length = 0;
ALTER ROLE $prsProdRole SET log_min_duration_statement = -1;
SELECT set_config('app.current_tenant_id', '$TenantId', false);
UPDATE core_meta.plugin_db_role_binding SET settings_status = 'APPLIED', settings_applied_at = now() WHERE role_name = '$prsProdRole';
"@ | Out-Null

    $rp2 = Invoke-JsonApi -Method "POST" -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/restore-runs" `
        -Headers $SvcHeaders -Body @{ backup_id = $backupId; mode = "RESTORE"; reason = "Q13_PROD_RESTORE" }
    Assert-True ($rp2.Status -eq 200 -and $rp2.Json.data.restore_strategy -eq "RESTORE_IN_PLACE") `
        "Phase-2 PRODUCTION restore-runs returned 200 RESTORE_IN_PLACE"

    $viewCountBeforeRestore = [int](Invoke-Psql $ProdDb "SELECT count(*) FROM pg_views WHERE schemaname='$Schema' AND viewname='api_employee_identity_v';")
    Assert-True ($viewCountBeforeRestore -eq 0) "Core dropped api_employee_identity_v before production pg_restore --clean"

    $prodRunId = $rp2.Json.data.restore_run_id
    $prsProdPass = $rp2.Json.data.connection.password
    $env:PGPASSWORD = $prsProdPass
    try {
        $psi = New-Object System.Diagnostics.ProcessStartInfo
        $psi.FileName = "docker"
        $psi.Arguments = "exec -i -e PGPASSWORD $PgContainer pg_restore --no-owner --no-privileges --role=$OwnerRole --schema=$Schema --clean --if-exists --single-transaction --exit-on-error -L $containerToc -h 127.0.0.1 -p 5432 -U $prsProdRole -d $ProdDb"
        $psi.RedirectStandardInput = $true
        $psi.RedirectStandardError = $true
        $psi.UseShellExecute = $false
        $proc = [System.Diagnostics.Process]::Start($psi)
        $bytes = [System.IO.File]::ReadAllBytes($DownloadedDump)
        $proc.StandardInput.BaseStream.Write($bytes, 0, $bytes.Length)
        $proc.StandardInput.Close()
        $errTxt = $proc.StandardError.ReadToEnd()
        $proc.WaitForExit()
        if ($proc.ExitCode -ne 0) { throw "PRODUCTION pg_restore failed rc=$($proc.ExitCode): $errTxt" }
    } finally {
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
        Invoke-DockerQuiet @("exec", $PgContainer, "rm", "-f", $containerToc) | Out-Null
    }

    $rpComplete = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/internal/plugin-db/$PluginKey/restore-runs/$prodRunId/complete" `
        -Headers $SvcHeaders -Body @{
            status                   = "SUCCEEDED"
            restored_at              = [DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ")
            schema_fingerprint_after = $fingerprint
            table_count              = 1
        }
    Assert-True ($rpComplete.Status -eq 200 -and $rpComplete.Json.data.status -eq "VERIFIED") `
        "PRODUCTION restore complete -> Core VERIFIED (post-restore repair + contract view reprovision)" `
        "status=$($rpComplete.Status) body=$($rpComplete.Raw)"

    $prodRows = [int](Invoke-Psql $ProdDb "SELECT count(*) FROM $Schema.plg_employee_profiles;")
    $corruptedRows = [int](Invoke-Psql $ProdDb "SELECT count(*) FROM $Schema.plg_employee_profiles WHERE employee_code='EMP-CORRUPTED';")
    $prodOwner = Invoke-Psql $ProdDb "SELECT pg_get_userbyid(relowner) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='$Schema' AND c.relname='plg_employee_profiles';"
    $viewOwner = Invoke-Psql $ProdDb "SELECT pg_get_userbyid(relowner) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='$Schema' AND c.relname='api_employee_identity_v';"
    $consumerCanSelect = Invoke-Psql $ProdDb "SELECT has_table_privilege('$ConsumerAppRole', '$Schema.api_employee_identity_v', 'SELECT');"
    $prsProdRemaining = [int](Invoke-Psql "postgres" "SELECT count(*) FROM pg_roles WHERE rolname='$prsProdRole';")
    Assert-True ($prodRows -eq 2 -and $corruptedRows -eq 0 -and $prodOwner -eq $OwnerRole) `
        "PRODUCTION DB data rolled back cleanly (rows=$prodRows, corrupted=$corruptedRows, owner=$prodOwner)"
    Assert-True ($viewOwner -eq "openerp_meta" -and $consumerCanSelect -eq "t") `
        "Contract view api_employee_identity_v reprovisioned (owner=$viewOwner, consumer_select=$consumerCanSelect)"
    Assert-True ($prsProdRemaining -eq 0) `
        "DROP ROLE $prsProdRole confirmed (remaining=$prsProdRemaining)"

    $Result = "PASS"
    Write-Output "=============================================================="
    Write-Output "Q13_E2E_RESULT=PASS"
    Write-Output "=============================================================="
} finally {
    Write-Output "--- Cleanup temporary container, MinIO objects, disposable DBs"
    Invoke-DockerQuiet @("rm", "-f", $CoreContainer) | Out-Null
    if ($PlatformSessionId) {
        Invoke-DockerQuiet @("exec", "openerp-redis", "redis-cli", "-a", "openerp_redis_password", "DEL", "session:$PlatformSessionId") | Out-Null
    }
    foreach ($k in $UploadedKeys) {
        try { node $Helper s3-delete $MinioHostEndpoint $MinioBucket $k 2>$null | Out-Null } catch {}
    }
    try { Invoke-Psql "postgres" "DROP DATABASE IF EXISTS $ProdDb WITH (FORCE);" | Out-Null } catch {}
    try { Invoke-Psql "postgres" "DROP DATABASE IF EXISTS $DrillDb WITH (FORCE);" | Out-Null } catch {}
    try { Invoke-Psql "postgres" "DO `$`$ DECLARE r text; BEGIN FOR r IN SELECT rolname FROM pg_roles WHERE rolname ~ '^(pdb|pbk|prs)_aaaaaaaa_' LOOP EXECUTE 'DROP ROLE IF EXISTS ' || quote_ident(r); END LOOP; END `$`$;" | Out-Null } catch {}
    try { Invoke-Psql "postgres" "DROP ROLE IF EXISTS $OwnerRole, $AppRole, $BackupRoleGroup, $ReaderRole, $ConsumerAppRole;" | Out-Null } catch {}
    Remove-Item -Path $TempDir -Recurse -Force -ErrorAction SilentlyContinue
    Write-Output "Q13_CLEANUP_DONE (RESULT=$Result)"
}
if ($Result -ne "PASS") { exit 1 }
