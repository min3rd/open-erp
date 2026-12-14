# =====================================================================
# Sprint 21 / TASK-629 — E2E 3-Container Harness (T21-11, T21-08, M-10, M-11)
#
# Runs 3 REAL separate Docker containers on openerp-net with ZERO mocks of
# PluginRuntimeGatewayService:
#   1. openerp-s21-core     (Core Backend: HTTP 18280->8080, gRPC 19290,
#                            Outbox Relay + Cross-Plugin Kafka Consumer)
#   2. openerp-s21-form     (form plugin: HTTP 18291->8080,
#                            FORM_ENTITY_WRITE_MODE=OUTBOX)
#   3. openerp-s21-employee (employee plugin: HTTP 18292->8080,
#                            PLUGIN_DISPATCH_PUBLIC_KEY_LOCATION=/app/keys/publicKey.pem)
#
# Connected to REAL background infra containers (never restarted):
#   openerp-postgres-primary (5432), openerp-redis (6379), openerp-kafka (9092).
#
# Proves over real container-to-container HTTP:
#   - M-10: Public runtime gateway path /api/v1/plugins/runtime/employee/.../internal-entity-write
#           returns 403 PLUGIN_RUNTIME_PATH_FORBIDDEN.
#   - M-11: Disallowed field on /api/v1/internal/cross-plugin-writes
#           returns 403 CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN (0 writes).
#   - T21-11: form OUTBOX submit -> Core outbox -> Kafka openerp.events ->
#             Core dispatcher mints RS256 aud=plugin-dispatch (exp<=60s) ->
#             HTTP POST http://openerp-s21-employee:8080/api/v1/employee/internal-entity-write ->
#             real DB write to plg_employee_profiles + plg_employee_cross_plugin_inbox ->
#             settlement APPLIED -> form read-repair status=OK -> idempotent replay (0 duplicates).
#   - T21-08 (S-30):
#       (a) PROXY rollback (entity-write-proxy-retired=false): Core
#           POST /api/v1/internal/entity-write/employee -> HTTP POST
#           http://openerp-s21-employee:8080/api/v1/employee/internal/entity-write -> real DB write;
#       (b) Bidirectional idempotency PROXY <-> OUTBOX via shared inbox (0 duplicates);
#       (c) Retirement switch (entity-write-proxy-retired=true): BOTH Core proxy
#           AND employee legacy handler return 410 ENTITY_WRITE_PROXY_RETIRED.
#       D-20: the target legacy path is plugin-scoped (/api/v1/{pluginId}/internal/entity-write)
#       so the in-process bundle can load employee + catalog in one JVM; the Core
#       public API /api/v1/internal/entity-write/{pluginId} is unchanged.
#
# Cleans up all 3 temporary containers + disposable DB in finally.
# =====================================================================
$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RepoRoot = (Resolve-Path (Join-Path $ScriptDir "..\..\..")).Path
$Helper = Join-Path $ScriptDir "s21_e2e_helper.mjs"
$PrivateKey = Join-Path $RepoRoot "src\backend\src\main\resources\privateKey.pem"
$PublicKey = Join-Path $RepoRoot "src\backend\src\main\resources\publicKey.pem"
$BackendApp = Join-Path $RepoRoot "src\backend\target\quarkus-app"
$FormApp = Join-Path $RepoRoot "plugins\form\target\quarkus-app"
$EmployeeApp = Join-Path $RepoRoot "plugins\employee\target\quarkus-app"

foreach ($appDir in @($BackendApp, $FormApp, $EmployeeApp)) {
    if (-not (Test-Path (Join-Path $appDir "quarkus-run.jar"))) {
        throw "Missing quarkus-app build at $appDir"
    }
}

$PgContainer = "openerp-postgres-primary"
$CoreContainer = "openerp-s21-core"
$FormContainer = "openerp-s21-form"
$EmpContainer = "openerp-s21-employee"

$CoreHostPort = 18280
$CoreGrpcPort = 19290
$FormHostPort = 18291
$EmpHostPort = 18292
$CoreBaseUrl = "http://127.0.0.1:$CoreHostPort"
$FormBaseUrl = "http://127.0.0.1:$FormHostPort"
$EmpBaseUrl = "http://127.0.0.1:$EmpHostPort"

$RunSuffix = [Guid]::NewGuid().ToString("N").Substring(0, 6)
$TestDb = "openerp_s21_t21"
$ConsumerGroup = "openerp-s21-t21-$RunSuffix"
$TenantId = "bbbbbbbb-2222-4222-8222-000000000021"
$UserId = "bbbbbbbb-2222-4222-8222-000000000099"
$FormSchema = "tenant_bbbbbbbb_form"
$EmpSchema = "tenant_bbbbbbbb_employee"
# Data-plane service token for the employee container. The Core dispatch token
# is control-plane only (aud=plugin-dispatch); the SDK falls back to this token
# for the employee's own gateway writes (T21-11).
$EmpDataSvcJwt = (node $Helper jwt-service $PrivateKey $TenantId "employee" "plugin-data").Trim()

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

function Wait-HttpLive {
    # Windows + Docker Desktop reads the read-only quarkus-app bind mount slowly,
    # so a cold Quarkus boot can take several minutes (observed >120s). Wait up to
    # 10 minutes before declaring a container unhealthy.
    param([string]$Name, [string]$Url, [string]$Container, [int]$MaxAttempts = 300)
    for ($i = 0; $i -lt $MaxAttempts; $i++) {
        Start-Sleep -Seconds 2
        try {
            $h = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 3
            if ($h.StatusCode -eq 200) {
                Write-Output "  [PASS] $Name live ($Url)"
                return
            }
        } catch {}
    }
    $logs = (Invoke-DockerQuiet @("logs", "--tail", "60", $Container)).Output
    throw "$Name ($Container) did not become live in time:`n$logs"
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
        TimeoutSec  = 60
    }
    if ($null -ne $Body) {
        $params.Body = ($Body | ConvertTo-Json -Depth 12 -Compress)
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
    param([bool]$Condition, [string]$Message)
    if (-not $Condition) {
        throw "ASSERTION FAILED: $Message"
    }
    Write-Output "  [PASS] $Message"
}

function Start-CoreContainer {
    param([bool]$ProxyRetired)
    Invoke-DockerQuiet @("rm", "-f", $CoreContainer) | Out-Null
    $retiredVal = if ($ProxyRetired) { "true" } else { "false" }
    $BackendMount = ($BackendApp -replace "\\", "/") + ":/app/quarkus-app:ro"
    $res = Invoke-DockerQuiet @(
        "run", "-d", "--name", $CoreContainer, "--network", "openerp-net", "--memory=1024m",
        "-p", "${CoreHostPort}:8080",
        "-v", $BackendMount,
        "-e", "QUARKUS_PROFILE=dev",
        "-e", "QUARKUS_HTTP_PORT=8080",
        "-e", "QUARKUS_GRPC_SERVER_PORT=$CoreGrpcPort",
        "-e", "QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://postgres-primary:5432/$TestDb",
        "-e", "QUARKUS_DATASOURCE_USERNAME=openerp",
        "-e", "QUARKUS_DATASOURCE_PASSWORD=openerp_dev_password",
        "-e", "QUARKUS_FLYWAY_MIGRATE_AT_START=true",
        "-e", "QUARKUS_REDIS_HOSTS=redis://:openerp_redis_password@redis:6379",
        "-e", "OPENERP_OUTBOX_ENABLED=true",
        "-e", "OPENERP_OUTBOX_RELAY_INTERVAL_SECONDS=1",
        "-e", "OPENERP_OUTBOX_KAFKA_BOOTSTRAP_SERVERS=kafka:29092",
        "-e", "KAFKA_BOOTSTRAP_SERVERS=kafka:29092",
        "-e", "OPENERP_CROSS_PLUGIN_WRITE_ENABLED=true",
        "-e", "OPENERP_CROSS_PLUGIN_WRITE_KAFKA_CONSUMER_ENABLED=true",
        "-e", "OPENERP_CROSS_PLUGIN_WRITE_CONSUMER_GROUP=$ConsumerGroup",
        "-e", "OPENERP_CROSS_PLUGIN_WRITE_KAFKA_POLL_MS=250",
        "-e", "OPENERP_CROSS_PLUGIN_WRITE_KAFKA_AUTO_OFFSET_RESET=latest",
        "-e", "OPENERP_PLUGIN_DATA_ENTITY_WRITE_PROXY_RETIRED=$retiredVal",
        "-e", "OPENERP_PLUGIN_DB_BACKUP_ROOT=/tmp/openerp-t21-backups",
        "-e", "OPENERP_PLUGIN_DB_RESTORE_DRILL_DATABASE=${TestDb}_drill",
        "-e", "OPENERP_PLUGIN_DB_CREDENTIAL_EXPIRE_JOB_ENABLED=false",
        "eclipse-temurin:21-jre-alpine", "java", "-Xmx768m", "-jar", "/app/quarkus-app/quarkus-run.jar"
    )
    if ($res.ExitCode -ne 0) { throw "Failed to start ${CoreContainer}: $($res.Output)" }
    Wait-HttpLive -Name "Core ($CoreContainer, proxyRetired=$retiredVal)" -Url "$CoreBaseUrl/q/health/live" -Container $CoreContainer
}

function Start-EmployeeContainer {
    param([bool]$ProxyRetired)
    Invoke-DockerQuiet @("rm", "-f", $EmpContainer) | Out-Null
    $retiredVal = if ($ProxyRetired) { "true" } else { "false" }
    $EmpMount = ($EmployeeApp -replace "\\", "/") + ":/app/quarkus-app:ro"
    $KeyMount = ($PublicKey -replace "\\", "/") + ":/app/keys/publicKey.pem:ro"
    $res = Invoke-DockerQuiet @(
        "run", "-d", "--name", $EmpContainer, "--network", "openerp-net", "--memory=512m",
        "-p", "${EmpHostPort}:8080",
        "-v", $EmpMount,
        "-v", $KeyMount,
        "-e", "QUARKUS_HTTP_PORT=8080",
        "-e", "PLUGIN_KEY=employee",
        "-e", "PLUGIN_SCOPE=tenant",
        "-e", "TENANT_ID=$TenantId",
        "-e", "OPENERP_CORE_URL=http://${CoreContainer}:8080",
        "-e", "PLUGIN_DATA_GATEWAY_URL=http://${CoreContainer}:${CoreGrpcPort}",
        "-e", "PLUGIN_DATA_MODE=GATEWAY",
        "-e", "PLUGIN_SERVICE_TOKEN=$EmpDataSvcJwt",
        "-e", "PLUGIN_DISPATCH_PUBLIC_KEY_LOCATION=/app/keys/publicKey.pem",
        "-e", "OPENERP_PLUGIN_DATA_ENTITY_WRITE_PROXY_RETIRED=$retiredVal",
        "-e", "QUARKUS_REDIS_HOSTS=redis://:openerp_redis_password@redis:6379",
        "eclipse-temurin:21-jre-alpine", "java", "-Xmx384m", "-jar", "/app/quarkus-app/quarkus-run.jar"
    )
    if ($res.ExitCode -ne 0) { throw "Failed to start ${EmpContainer}: $($res.Output)" }
    Wait-HttpLive -Name "Employee ($EmpContainer, proxyRetired=$retiredVal)" -Url "$EmpBaseUrl/q/health/live" -Container $EmpContainer
}

function Start-FormContainer {
    Invoke-DockerQuiet @("rm", "-f", $FormContainer) | Out-Null
    $FormMount = ($FormApp -replace "\\", "/") + ":/app/quarkus-app:ro"
    $res = Invoke-DockerQuiet @(
        "run", "-d", "--name", $FormContainer, "--network", "openerp-net", "--memory=512m",
        "-p", "${FormHostPort}:8080",
        "-v", $FormMount,
        "-e", "QUARKUS_HTTP_PORT=8080",
        "-e", "PLUGIN_KEY=form",
        "-e", "PLUGIN_SCOPE=tenant",
        "-e", "TENANT_ID=$TenantId",
        "-e", "OPENERP_CORE_URL=http://${CoreContainer}:8080",
        "-e", "PLUGIN_DATA_GATEWAY_URL=http://${CoreContainer}:${CoreGrpcPort}",
        "-e", "PLUGIN_DATA_MODE=GATEWAY",
        "-e", "FORM_ENTITY_WRITE_MODE=OUTBOX",
        "-e", "QUARKUS_REDIS_HOSTS=redis://:openerp_redis_password@redis:6379",
        "eclipse-temurin:21-jre-alpine", "java", "-Xmx384m", "-jar", "/app/quarkus-app/quarkus-run.jar"
    )
    if ($res.ExitCode -ne 0) { throw "Failed to start ${FormContainer}: $($res.Output)" }
    Wait-HttpLive -Name "Form ($FormContainer)" -Url "$FormBaseUrl/q/health/live" -Container $FormContainer
}

$Result = "FAIL"
try {
    Write-Output "=============================================================="
    Write-Output "Sprint 21 / TASK-629 — 3-Container Real HTTP E2E (T21-11/08)"
    Write-Output "=============================================================="

    # 1. Disposable DB + DBA roles
    Write-Output "--- Step 1: Provision disposable DB $TestDb"
    $initSql = Get-Content (Join-Path $RepoRoot "docker\postgres\init\04-create-plugin-db-roles.sql") -Raw
    Invoke-Psql "postgres" $initSql | Out-Null
    Invoke-Psql "postgres" "DROP DATABASE IF EXISTS $TestDb WITH (FORCE);" | Out-Null
    Invoke-Psql "postgres" "CREATE DATABASE $TestDb OWNER openerp;" | Out-Null
    Invoke-Psql "postgres" "REVOKE CREATE, CONNECT ON DATABASE $TestDb FROM PUBLIC; GRANT CONNECT ON DATABASE $TestDb TO openerp, openerp_provisioner;" | Out-Null

    # 2. Boot 3 REAL containers on openerp-net
    Write-Output "--- Step 2: Start 3 real containers (Core + form + employee)"
    Start-CoreContainer -ProxyRetired $false
    Start-FormContainer
    Start-EmployeeContainer -ProxyRetired $false

    # 3. Seed tenant, real manifests (plugin.json), ACTIVE tenant_plugins, entity registry, real plugin migrations
    Write-Output "--- Step 3: Seed tenant, real plugin.json manifests, entity_registry & plugin schemas"
    $formManifestPath = Join-Path $RepoRoot "plugins\form\plugin.json"
    $empManifestPath = Join-Path $RepoRoot "plugins\employee\plugin.json"
    $formManifestObj = Get-Content $formManifestPath -Raw | ConvertFrom-Json
    $empManifestObj = Get-Content $empManifestPath -Raw | ConvertFrom-Json
    $formVersion = $formManifestObj.version
    $empVersion = $empManifestObj.version
    $formManifestB64 = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes((Get-Content $formManifestPath -Raw)))
    $empManifestB64 = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes((Get-Content $empManifestPath -Raw)))

    $SeedSql = @"
CREATE EXTENSION IF NOT EXISTS btree_gist;

INSERT INTO tenants (id, name, slug, status)
VALUES ('$TenantId', 'T21 3-Container Tenant', 't21-3c-tenant', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, email, status)
VALUES ('$UserId', 't21-user@openerp.local', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO user_tenants (user_id, tenant_id, role, is_default)
VALUES ('$UserId', '$TenantId', 'ADMIN', true)
ON CONFLICT (user_id, tenant_id) DO NOTHING;

INSERT INTO plugin_catalog (id, plugin_key, name_key, description_key, visibility, catalog_status)
VALUES
    ('22222222-1111-4111-8111-000000000001', 'form', 'plugin.form.name', 'plugin.form.desc', 'PLATFORM', 'ACTIVE'),
    ('22222222-1111-4111-8111-000000000002', 'employee', 'plugin.employee.name', 'plugin.employee.desc', 'PLATFORM', 'ACTIVE')
ON CONFLICT (plugin_key) DO NOTHING;

INSERT INTO plugin_versions (id, catalog_id, version, release_status, core_compatibility, manifest)
VALUES
    (gen_random_uuid(), (SELECT id FROM plugin_catalog WHERE plugin_key = 'form'), '$formVersion', 'PUBLISHED', '>=1.0.0',
     convert_from(decode('$formManifestB64', 'base64'), 'UTF8')::jsonb),
    (gen_random_uuid(), (SELECT id FROM plugin_catalog WHERE plugin_key = 'employee'), '$empVersion', 'PUBLISHED', '>=1.0.0',
     convert_from(decode('$empManifestB64', 'base64'), 'UTF8')::jsonb)
ON CONFLICT (catalog_id, version) DO UPDATE SET release_status = 'PUBLISHED', manifest = EXCLUDED.manifest;

INSERT INTO tenant_plugins (id, tenant_id, catalog_id, plugin_key, status, installed_version, storage_schema, deploy_ref, data_access_mode)
VALUES
    (gen_random_uuid(), '$TenantId', (SELECT id FROM plugin_catalog WHERE plugin_key = 'form'), 'form', 'ACTIVE', '$formVersion',
     '$FormSchema', '{"runtime":"docker","deployment":"$FormContainer","service":"$FormContainer"}'::jsonb, 'GATEWAY'),
    (gen_random_uuid(), '$TenantId', (SELECT id FROM plugin_catalog WHERE plugin_key = 'employee'), 'employee', 'ACTIVE', '$empVersion',
     '$EmpSchema', '{"runtime":"docker","deployment":"$EmpContainer","service":"$EmpContainer"}'::jsonb, 'GATEWAY')
ON CONFLICT (tenant_id, plugin_key) DO UPDATE
   SET status = 'ACTIVE', installed_version = EXCLUDED.installed_version,
       storage_schema = EXCLUDED.storage_schema, deploy_ref = EXCLUDED.deploy_ref;

INSERT INTO sys_entity_registry (plugin_id, entity_name, storage_type, table_or_collection, schema_definition)
VALUES ('employee', 'Employee', 'TENANT', 'plg_employee_profiles', '{}'::jsonb)
ON CONFLICT (plugin_id, entity_name) DO UPDATE SET storage_type = 'TENANT', table_or_collection = 'plg_employee_profiles';

CREATE SCHEMA IF NOT EXISTS $FormSchema;
CREATE SCHEMA IF NOT EXISTS $EmpSchema;
"@
    Invoke-Psql $TestDb $SeedSql | Out-Null

    # Apply real form & employee SQL migrations
    foreach ($mig in @(
        "plugins\form\migrations\V1.0.0__form_schema.sql",
        "plugins\form\migrations\V1.1.0__form_entity_write_async.sql"
    )) {
        $sql = "SET search_path TO $FormSchema, public;`n" + (Get-Content (Join-Path $RepoRoot $mig) -Raw)
        Invoke-Psql $TestDb $sql | Out-Null
    }
    foreach ($mig in @(
        "plugins\employee\migrations\V1.0.0__employee_schema.sql",
        "plugins\employee\migrations\V1.0.1__employee_offboarding.sql",
        "plugins\employee\migrations\V1.0.2__employee_onboarding_campaign_privacy.sql",
        "plugins\employee\migrations\V1.2.0__employee_workflow_runtime.sql",
        "plugins\employee\migrations\V1.2.1__employee_cross_plugin_write_inbox.sql",
        "plugins\employee\migrations\V1.2.2__employee_inbox_system_columns.sql"
    )) {
        $sql = "SET search_path TO $EmpSchema, public;`n" + (Get-Content (Join-Path $RepoRoot $mig) -Raw)
        Invoke-Psql $TestDb $sql | Out-Null
    }
    Write-Output "  [PASS] Real plugin manifests + form/employee migrations applied"

    # Mint real RS256 tokens (never logged)
    $FormRuntimeJwt = (node $Helper jwt-runtime $PrivateKey $TenantId "form" $UserId "form:definition:manage,form:response:read").Trim()
    $FormPublicJwt = (node $Helper jwt-runtime $PrivateKey $TenantId "form" "" "").Trim()
    $FormSvcJwt = (node $Helper jwt-service $PrivateKey $TenantId "form" "plugin-data").Trim()

    # 4. M-10: Public runtime gateway rejects internal-entity-write -> 403 PLUGIN_RUNTIME_PATH_FORBIDDEN
    Write-Output "--- Step 4: M-10 negative exposure check on Core public runtime gateway"
    $m10Resp = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/plugins/runtime/employee/api/v1/employee/internal-entity-write" `
        -Headers @{ "X-Plugin-Token" = $FormRuntimeJwt } `
        -Body @{ event_id = [Guid]::NewGuid().ToString(); target_entity = "Employee"; record = @{ employee_code = "HACK"; full_name = "Hack" } }
    Assert-True ($m10Resp.Status -eq 403 -and $m10Resp.Json.code -eq "PLUGIN_RUNTIME_PATH_FORBIDDEN") `
        "M-10: Public gateway blocks internal-entity-write with 403 PLUGIN_RUNTIME_PATH_FORBIDDEN"

    # 5. M-11: Disallowed field rejected by Core authorization -> 403 CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN
    Write-Output "--- Step 5: M-11 producer/field allowlist negative check"
    $m11Resp = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/internal/cross-plugin-writes" `
        -Headers @{ "X-Plugin-Service-Token" = $FormSvcJwt } `
        -Body @{
            target_plugin   = "employee"
            target_entity   = "Employee"
            idempotency_key = "m11-disallowed-001"
            record          = @{ employee_code = "EMP-M11"; full_name = "Disallowed Field Test"; forbidden_salary_hack = 999999 }
        }
    Assert-True ($m11Resp.Status -eq 403 -and $m11Resp.Json.code -eq "CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN") `
        "M-11: Field outside allowlist rejected with 403 CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN" `
        "status=$($m11Resp.Status) body=$($m11Resp.Raw)"

    # 6. T21-11: Real 3-container OUTBOX -> Kafka -> aud=plugin-dispatch -> employee HTTP -> DB + settlement APPLIED + idempotency
    Write-Output "--- Step 6: T21-11 Real 3-Container OUTBOX -> Kafka -> Dispatch -> Employee DB"
    $slug = "t21-11-onboarding-$RunSuffix"
    $createFormBody = @{
        slug        = $slug
        title       = "T21-11 Employee Onboarding"
        description = "Real 3-container E2E form"
        document    = @{
            items = @(
                @{ ref = "emp_code"; type = "SHORT_TEXT"; label = "Employee Code"; required = $true },
                @{ ref = "emp_name"; type = "SHORT_TEXT"; label = "Full Name"; required = $true }
            )
        }
        entityMapping = @{
            emp_code = @{ target_plugin = "employee"; target_entity = "Employee"; target_field = "employee_code" }
            emp_name = @{ target_plugin = "employee"; target_entity = "Employee"; target_field = "full_name" }
        }
    }
    $formCreated = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/plugins/runtime/form/api/v1/form/forms" `
        -Headers @{ "X-Plugin-Token" = $FormRuntimeJwt } `
        -Body $createFormBody
    Assert-True ($formCreated.Status -eq 200 -and $formCreated.Json.success -eq $true) `
        "Created form definition via Core Runtime Gateway -> openerp-s21-form HTTP" `
        "status=$($formCreated.Status) body=$($formCreated.Raw)"
    $formId = $formCreated.Json.data.id

    $formPub = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/plugins/runtime/form/api/v1/form/forms/$formId/publish" `
        -Headers @{ "X-Plugin-Token" = $FormRuntimeJwt }
    Assert-True ($formPub.Status -eq 200 -and $formPub.Json.success -eq $true) `
        "Published form $slug" `
        "status=$($formPub.Status) body=$($formPub.Raw)"

    # Submit response -> form OUTBOX -> Core /internal/cross-plugin-writes -> Kafka -> Core dispatcher -> employee container HTTP!
    $t21Key = "t21-11-submit-$RunSuffix"
    $submitBody = @{
        answers         = @{ emp_code = "EMP-T21-11"; emp_name = "Real Three Container Employee" }
        responder_email = "candidate@openerp.local"
        idempotency_key = $t21Key
    }
    $submitted = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/plugins/runtime/form/api/v1/form/public/forms/$slug/responses" `
        -Headers @{ "X-Plugin-Token" = $FormPublicJwt } `
        -Body $submitBody
    Assert-True ($submitted.Status -eq 200 -and $submitted.Json.success -eq $true) `
        "Submitted form response via Core -> openerp-s21-form (OUTBOX mode)" `
        "status=$($submitted.Status) body=$($submitted.Raw)"
    $responseId = $submitted.Json.data.id
    $crossPluginKey = "form:$responseId"

    # Poll form response read-repair until entity_write_status == OK (proving Kafka -> dispatch -> employee -> settlement -> read-repair)
    $settledStatus = ""
    for ($i = 0; $i -lt 90; $i++) {
        Start-Sleep -Seconds 1
        $respDetail = Invoke-JsonApi -Method "GET" `
            -Url "$CoreBaseUrl/api/v1/plugins/runtime/form/api/v1/form/responses/$responseId" `
            -Headers @{ "X-Plugin-Token" = $FormRuntimeJwt }
        if ($respDetail.Status -eq 200) {
            $settledStatus = $respDetail.Json.data.entity_write_status
            if ($settledStatus -eq "OK" -or $settledStatus -eq "FAILED") { break }
        }
    }
    if ($settledStatus -ne "OK") {
        Write-Output "  [DIAG] T21-11 status=$settledStatus body=$($respDetail.Raw)"
        $retryDiag = Invoke-Psql $TestDb "SELECT consumer_group, event_id, status, attempts, left(coalesce(last_error,''),160) FROM event_consumer_retry ORDER BY updated_at DESC LIMIT 5;"
        Write-Output "  [DIAG] retry=$retryDiag"
        $outboxDiag = Invoke-Psql $TestDb "SELECT event_type, status, attempts, left(coalesce(payload->>'error_code',''),80) FROM event_outbox ORDER BY created_at DESC LIMIT 5;"
        Write-Output "  [DIAG] outbox=$outboxDiag"
        $coreDiag = (Invoke-DockerQuiet @("logs", "--tail", "500", $CoreContainer)).Output
        ($coreDiag -split "`n" | Where-Object { $_ -match "Cross-plugin|dispatch|consumer|retry|PLUGIN_DATA|ERROR|WARN" } | Select-Object -Last 40) | ForEach-Object { Write-Output "  [DIAG-CORE] $_" }
        $empDiag = (Invoke-DockerQuiet @("logs", "--tail", "400", $EmpContainer)).Output
        ($empDiag -split "`n" | Where-Object { $_ -match "CrossPlugin|entity|write|PLUGIN_DATA|ERROR|WARN" } | Select-Object -Last 40) | ForEach-Object { Write-Output "  [DIAG-EMP] $_" }
        $formDiag = (Invoke-DockerQuiet @("logs", "--tail", "400", $FormContainer)).Output
        ($formDiag -split "`n" | Where-Object { $_ -match "entity|write|PLUGIN_DATA|ERROR|WARN" } | Select-Object -Last 30) | ForEach-Object { Write-Output "  [DIAG-FORM] $_" }
    }
    Assert-True ($settledStatus -eq "OK") `
        "T21-11: Real Kafka -> aud=plugin-dispatch -> openerp-s21-employee settled & read-repaired to entity_write_status=OK" `
        "status=$settledStatus body=$($respDetail.Raw)"

    $empCount = [int](Invoke-Psql $TestDb "SELECT count(*) FROM $EmpSchema.plg_employee_profiles WHERE employee_code = 'EMP-T21-11';")
    $inboxCount = [int](Invoke-Psql $TestDb "SELECT count(*) FROM $EmpSchema.plg_employee_cross_plugin_inbox WHERE idempotency_key = '$crossPluginKey';")
    $appliedEvents = [int](Invoke-Psql $TestDb "SELECT count(*) FROM event_outbox WHERE event_type = 'form.entity.write.applied' AND tenant_id = '$TenantId';")
    Assert-True ($empCount -eq 1 -and $inboxCount -eq 1 -and $appliedEvents -ge 1) `
        "T21-11 DB proof: employee_rows=$empCount, inbox_rows=$inboxCount, applied_settlement_events=$appliedEvents"

    # Idempotent replay (resubmit identical form key) -> 0 duplicates
    $replay = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/plugins/runtime/form/api/v1/form/public/forms/$slug/responses" `
        -Headers @{ "X-Plugin-Token" = $FormPublicJwt } `
        -Body $submitBody
    Start-Sleep -Seconds 2
    $empCountAfterReplay = [int](Invoke-Psql $TestDb "SELECT count(*) FROM $EmpSchema.plg_employee_profiles WHERE employee_code = 'EMP-T21-11';")
    Assert-True ($replay.Status -eq 200 -and $empCountAfterReplay -eq 1) `
        "T21-11 Idempotent replay: still exactly 1 employee row (0 duplicates)"

    # 7. T21-08 (S-30): PROXY rollback active (retired=false) + bidirectional PROXY <-> OUTBOX idempotency
    Write-Output "--- Step 7: T21-08 (S-30) PROXY rollback + bidirectional PROXY <-> OUTBOX idempotency"
    $proxyKey = "t21-08-proxy-$RunSuffix"
    $proxyResp = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/internal/entity-write/employee" `
        -Headers @{ "X-Plugin-Service-Token" = $FormSvcJwt } `
        -Body @{
            entity_name     = "Employee"
            idempotency_key = $proxyKey
            record          = @{ employee_code = "EMP-T21-08"; full_name = "Proxy Rollback Employee" }
        }
    Assert-True ($proxyResp.Status -eq 200 -and $proxyResp.Json.code -eq "ENTITY_WRITE_PROXY_SUCCESS") `
        "T21-08(a): Core PROXY forwarded to openerp-s21-employee /api/v1/employee/internal/entity-write -> 200 ENTITY_WRITE_PROXY_SUCCESS"

    $proxyEmpCount = [int](Invoke-Psql $TestDb "SELECT count(*) FROM $EmpSchema.plg_employee_profiles WHERE employee_code = 'EMP-T21-08';")
    Assert-True ($proxyEmpCount -eq 1) "T21-08(a): Real employee row EMP-T21-08 written via PROXY rollback"

    # Bidirectional idempotency:
    # (1) Replay T21-11's OUTBOX key ($crossPluginKey) through PROXY -> 200 no-op, 0 duplicate rows!
    $proxyReplayOfOutbox = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/internal/entity-write/employee" `
        -Headers @{ "X-Plugin-Service-Token" = $FormSvcJwt } `
        -Body @{
            entity_name     = "Employee"
            idempotency_key = $crossPluginKey
            record          = @{ employee_code = "EMP-T21-11"; full_name = "Real Three Container Employee" }
        }
    $emp11CountAfterProxy = [int](Invoke-Psql $TestDb "SELECT count(*) FROM $EmpSchema.plg_employee_profiles WHERE employee_code = 'EMP-T21-11';")
    Assert-True ($proxyReplayOfOutbox.Status -eq 200 -and $emp11CountAfterProxy -eq 1) `
        "T21-08(b1): OUTBOX -> PROXY replay idempotent (still 1 EMP-T21-11 row)"

    # (2) Replay T21-08's PROXY key ($proxyKey) through OUTBOX -> Kafka -> employee inbox dedupes, 0 duplicate rows!
    $outboxReplayOfProxy = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/internal/cross-plugin-writes" `
        -Headers @{ "X-Plugin-Service-Token" = $FormSvcJwt } `
        -Body @{
            target_plugin   = "employee"
            target_entity   = "Employee"
            idempotency_key = $proxyKey
            record          = @{ employee_code = "EMP-T21-08"; full_name = "Proxy Rollback Employee" }
        }
    Assert-True ($outboxReplayOfProxy.Status -eq 200) "T21-08(b2): Enqueued PROXY key via OUTBOX to verify reverse dedupe"
    Start-Sleep -Seconds 5
    $emp08CountAfterOutbox = [int](Invoke-Psql $TestDb "SELECT count(*) FROM $EmpSchema.plg_employee_profiles WHERE employee_code = 'EMP-T21-08';")
    Assert-True ($emp08CountAfterOutbox -eq 1) `
        "T21-08(b2): PROXY -> OUTBOX replay idempotent via shared inbox (still 1 EMP-T21-08 row)"

    # 8. T21-08(c): Flip entity-write-proxy-retired=true on BOTH Core and employee -> 410 ENTITY_WRITE_PROXY_RETIRED
    Write-Output "--- Step 8: T21-08(c) Flip entity-write-proxy-retired=true -> 410 ENTITY_WRITE_PROXY_RETIRED"
    Start-CoreContainer -ProxyRetired $true
    Start-EmployeeContainer -ProxyRetired $true

    $retiredCoreResp = Invoke-JsonApi -Method "POST" `
        -Url "$CoreBaseUrl/api/v1/internal/entity-write/employee" `
        -Headers @{ "X-Plugin-Service-Token" = $FormSvcJwt } `
        -Body @{
            entity_name     = "Employee"
            idempotency_key = "t21-08-retired-core-$RunSuffix"
            record          = @{ employee_code = "EMP-RET-1"; full_name = "Retired Test" }
        }
    Assert-True ($retiredCoreResp.Status -eq 410 -and $retiredCoreResp.Json.code -eq "ENTITY_WRITE_PROXY_RETIRED") `
        "T21-08(c1): Core /api/v1/internal/entity-write/employee returns 410 ENTITY_WRITE_PROXY_RETIRED"

    $empSvcJwt = (node $Helper jwt-service $PrivateKey $TenantId "employee" "plugin-data").Trim()
    $retiredEmpResp = Invoke-JsonApi -Method "POST" `
        -Url "$EmpBaseUrl/api/v1/employee/internal/entity-write" `
        -Headers @{ "X-Tenant-Id" = $TenantId; "X-Plugin-Service-Token" = $empSvcJwt } `
        -Body @{
            entity_name     = "Employee"
            idempotency_key = "t21-08-retired-emp-$RunSuffix"
            record          = @{ employee_code = "EMP-RET-2"; full_name = "Retired Direct Test" }
        }
    Assert-True ($retiredEmpResp.Status -eq 410 -and $retiredEmpResp.Json.code -eq "ENTITY_WRITE_PROXY_RETIRED") `
        "T21-08(c2): Employee /api/v1/employee/internal/entity-write returns 410 ENTITY_WRITE_PROXY_RETIRED"

    $Result = "PASS"
    Write-Output "=============================================================="
    Write-Output "T21_3CONTAINER_E2E_RESULT=PASS"
    Write-Output "=============================================================="
} finally {
    Write-Output "--- Cleanup 3 temporary containers + disposable DB $TestDb"
    Invoke-DockerQuiet @("rm", "-f", $CoreContainer, $FormContainer, $EmpContainer) | Out-Null
    try { Invoke-Psql "postgres" "DROP DATABASE IF EXISTS $TestDb WITH (FORCE);" | Out-Null } catch {}
    Write-Output "T21_3CONTAINER_CLEANUP_DONE (RESULT=$Result)"
}
if ($Result -ne "PASS") { exit 1 }
