package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Process runner for PostgreSQL {@code pg_dump} and {@code pg_restore}
 * supporting both local binaries (Linux/container production) and
 * {@code docker exec} (dev/CI Windows), plus D-19 TOC filtering to exclude
 * Core-owned contract views {@code api_*_v} (DES-DB-S21-001 0.12 §11, S-21,
 * M-06, D-19).
 *
 * <p>Security invariant: {@code PGPASSWORD} is ONLY passed via
 * {@link ProcessBuilder#environment()} (and {@code docker exec -e PGPASSWORD}
 * with no value in {@code argv}) and is NEVER logged or included in exceptions.</p>
 */
public class PluginDbPgToolRunner {

    public enum Mode {
        LOCAL,
        DOCKER_EXEC
    }

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,62}");
    private static final Pattern HOST_PATTERN = Pattern.compile("[A-Za-z0-9._-]{1,255}");
    private static final Pattern CONTAINER_PATTERN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.-]{0,127}");
    private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+)\\.(\\d+(?:\\.\\d+)?)");
    private static final Pattern CONTRACT_VIEW_NAME = Pattern.compile("^api_[a-z0-9_]+_v$", Pattern.CASE_INSENSITIVE);

    private final Mode mode;
    private final String dockerContainer;
    private final String pgDumpBinary;
    private final String pgRestoreBinary;
    private final int timeoutSeconds;
    private final int expectedMajorVersion;

    public record ToolVersion(String tool, String rawVersion, int majorVersion) {}

    public record FilteredToc(List<String> keptLines, List<String> excludedContractViews,
                              boolean excludedSchemaEntry, int tableCount) {
        public String asText() {
            return String.join("\n", keptLines) + "\n";
        }
    }

    public PluginDbPgToolRunner(PluginDataSettings settings) {
        this(
                parseMode(settings.backupPgToolMode()),
                settings.backupDockerContainer(),
                settings.backupPgDumpBinary(),
                settings.backupPgRestoreBinary(),
                settings.backupToolTimeoutSeconds(),
                settings.backupExpectedPgMajorVersion());
    }

    public PluginDbPgToolRunner(Mode mode, String dockerContainer, String pgDumpBinary,
                                String pgRestoreBinary, int timeoutSeconds,
                                int expectedMajorVersion) {
        this.mode = Objects.requireNonNull(mode, "mode");
        this.dockerContainer = (dockerContainer == null || dockerContainer.isBlank())
                ? "openerp-postgres-primary" : dockerContainer.trim();
        this.pgDumpBinary = (pgDumpBinary == null || pgDumpBinary.isBlank())
                ? "pg_dump" : pgDumpBinary.trim();
        this.pgRestoreBinary = (pgRestoreBinary == null || pgRestoreBinary.isBlank())
                ? "pg_restore" : pgRestoreBinary.trim();
        this.timeoutSeconds = Math.max(5, timeoutSeconds);
        this.expectedMajorVersion = Math.max(1, expectedMajorVersion);
        if (this.mode == Mode.DOCKER_EXEC && !CONTAINER_PATTERN.matcher(this.dockerContainer).matches()) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_BACKUP_TOOL_UNAVAILABLE,
                    "Docker container name for PostgreSQL tools is invalid", Map.of());
        }
    }

    public Mode mode() {
        return mode;
    }

    /** Verifies {@code pg_dump --version} matches the expected PostgreSQL major version (S-21). */
    public ToolVersion requirePgDumpVersion() {
        return requireToolVersion(pgDumpBinary, "pg_dump");
    }

    /** Verifies {@code pg_restore --version} matches the expected PostgreSQL major version (S-21). */
    public ToolVersion requirePgRestoreVersion() {
        return requireToolVersion(pgRestoreBinary, "pg_restore");
    }

    /**
     * Runs {@code pg_dump --format=custom --schema=<schema> --no-owner --no-privileges}
     * using the short-lived {@code pbk_*} credential and writes the dump to
     * {@code outputFile}. Never leaks {@code PGPASSWORD}.
     */
    public void runPgDump(PluginDbEndpoint endpoint, String schema,
                          PluginDbBackupCompression compression, boolean excludeContractViewsFlag,
                          Path outputFile) {
        Objects.requireNonNull(endpoint, "endpoint");
        Objects.requireNonNull(outputFile, "outputFile");
        requireIdentifier(schema, "schema");
        requireIdentifier(endpoint.database(), "database");
        requireIdentifier(endpoint.username(), "username");
        requireHost(endpoint.host());

        List<String> toolArgs = new ArrayList<>();
        toolArgs.add(pgDumpBinary);
        toolArgs.add("--format=custom");
        toolArgs.add("--schema=" + schema);
        if (excludeContractViewsFlag) {
            toolArgs.add("--exclude-table=" + schema + ".api_*_v");
        }
        toolArgs.add("--no-owner");
        toolArgs.add("--no-privileges");
        if (compression == PluginDbBackupCompression.ZSTD) {
            toolArgs.add("--compress=zstd");
        } else if (compression == PluginDbBackupCompression.GZIP) {
            toolArgs.add("--compress=gzip");
        } else if (compression == PluginDbBackupCompression.NONE) {
            toolArgs.add("--compress=0");
        }
        toolArgs.add("-h");
        toolArgs.add(effectiveHost(endpoint.host()));
        toolArgs.add("-p");
        toolArgs.add(String.valueOf(effectivePort(endpoint)));
        toolArgs.add("-U");
        toolArgs.add(endpoint.username());
        toolArgs.add("-d");
        toolArgs.add(endpoint.database());

        String password = endpoint.password() == null ? null : endpoint.password().value();
        ProcessResult result = execCapturingStdoutToFile(toolArgs, password, null, outputFile);
        if (result.exitCode() != 0) {
            String sanitizedErr = sanitizeStderr(result.stderr(), password);
            org.jboss.logging.Logger.getLogger(PluginDbPgToolRunner.class)
                    .warnf("pg_dump failed exit_code=%d schema=%s detail=%s",
                            result.exitCode(), schema, sanitizedErr);
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_BACKUP_DUMP_FAILED,
                    "pg_dump exited with a non-zero status",
                    Map.of("exit_code", result.exitCode(), "schema", schema));
        }
    }

    /**
     * Runs {@code pg_restore --list} against {@code dumpFile} and returns the
     * raw TOC lines.
     */
    public List<String> listToc(Path dumpFile) {
        Objects.requireNonNull(dumpFile, "dumpFile");
        List<String> toolArgs = new ArrayList<>();
        toolArgs.add(pgRestoreBinary);
        toolArgs.add("--list");
        ProcessResult result;
        if (mode == Mode.LOCAL) {
            toolArgs.add(dumpFile.toAbsolutePath().toString());
            result = execCapturingStdout(toolArgs, null, null);
        } else {
            result = execCapturingStdout(toolArgs, null, dumpFile);
        }
        if (result.exitCode() != 0) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_BACKUP_DUMP_FAILED,
                    "pg_restore --list failed to inspect backup TOC",
                    Map.of("exit_code", result.exitCode()));
        }
        String text = new String(result.stdout(), StandardCharsets.UTF_8);
        return text.lines().toList();
    }

    /**
     * D-19 TOC filter: removes every TOC entry belonging to Core-owned contract
     * views matching {@code api_*_v} (including {@code VIEW},
     * {@code MATERIALIZED VIEW}, {@code RULE}, {@code COMMENT}, {@code ACL},
     * {@code DEFAULT ACL}), and optionally strips the top-level {@code SCHEMA}
     * entry when restoring into a pre-provisioned schema (M-06).
     */
    public static FilteredToc filterToc(List<String> rawLines, String targetSchema,
                                        boolean stripSchemaEntry) {
        List<String> kept = new ArrayList<>();
        List<String> excludedViews = new ArrayList<>();
        boolean excludedSchema = false;
        int tableCount = 0;

        for (String line : rawLines) {
            String trimmed = line == null ? "" : line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith(";")) {
                kept.add(line == null ? "" : line);
                continue;
            }
            ParsedTocEntry entry = parseTocLine(trimmed);
            if (entry == null) {
                kept.add(line);
                continue;
            }
            if (stripSchemaEntry && "SCHEMA".equalsIgnoreCase(entry.desc())
                    && (targetSchema == null || targetSchema.equals(entry.name()))) {
                excludedSchema = true;
                continue;
            }
            if (isContractViewEntry(entry)) {
                excludedViews.add(entry.desc() + " " + entry.schema() + "." + entry.name());
                continue;
            }
            if ("TABLE".equalsIgnoreCase(entry.desc())) {
                tableCount++;
            }
            kept.add(line);
        }
        return new FilteredToc(List.copyOf(kept), List.copyOf(excludedViews), excludedSchema, tableCount);
    }

    /**
     * Executes {@code pg_restore} using the short-lived {@code prs_*} credential
     * and the D-19 filtered TOC file ({@code -L}).
     *
     * <ul>
     *   <li>{@link PluginDbRestoreStrategy#DRILL_EMPTY_SCHEMA}: NO {@code --clean},
     *       uses {@code --no-owner --no-privileges --role=<schema>_owner --schema=<schema> --exit-on-error -L <toc> -j 1}.</li>
     *   <li>{@link PluginDbRestoreStrategy#RESTORE_IN_PLACE}: uses
     *       {@code --no-owner --no-privileges --role=<schema>_owner --schema=<schema> --clean --if-exists --single-transaction --exit-on-error -L <toc>}.</li>
     * </ul>
     */
    public void runPgRestore(PluginDbEndpoint endpoint, String targetSchema,
                             PluginDbRestoreStrategy strategy, Path dumpFile, Path filteredTocFile) {
        Objects.requireNonNull(endpoint, "endpoint");
        Objects.requireNonNull(strategy, "strategy");
        Objects.requireNonNull(dumpFile, "dumpFile");
        Objects.requireNonNull(filteredTocFile, "filteredTocFile");
        requireIdentifier(targetSchema, "target_schema");
        requireIdentifier(endpoint.database(), "database");
        requireIdentifier(endpoint.username(), "username");
        requireHost(endpoint.host());

        String ownerRole = targetSchema + "_owner";
        requireIdentifier(ownerRole, "owner_role");

        String password = endpoint.password() == null ? null : endpoint.password().value();
        String containerTocPath = null;
        try {
            String tocArgPath;
            if (mode == Mode.DOCKER_EXEC) {
                containerTocPath = "/tmp/openerp_toc_" + UUID.randomUUID().toString().replace("-", "") + ".list";
                copySmallFileIntoContainer(filteredTocFile, containerTocPath);
                tocArgPath = containerTocPath;
            } else {
                tocArgPath = filteredTocFile.toAbsolutePath().toString();
            }

            List<String> toolArgs = new ArrayList<>();
            toolArgs.add(pgRestoreBinary);
            toolArgs.add("--no-owner");
            toolArgs.add("--no-privileges");
            toolArgs.add("--role=" + ownerRole);
            toolArgs.add("--schema=" + targetSchema);
            if (strategy == PluginDbRestoreStrategy.RESTORE_IN_PLACE) {
                toolArgs.add("--clean");
                toolArgs.add("--if-exists");
                toolArgs.add("--single-transaction");
            } else {
                // DRILL_EMPTY_SCHEMA: explicitly NO --clean (M-06).
                toolArgs.add("-j");
                toolArgs.add("1");
            }
            toolArgs.add("--exit-on-error");
            toolArgs.add("-L");
            toolArgs.add(tocArgPath);
            toolArgs.add("-h");
            toolArgs.add(effectiveHost(endpoint.host()));
            toolArgs.add("-p");
            toolArgs.add(String.valueOf(effectivePort(endpoint)));
            toolArgs.add("-U");
            toolArgs.add(endpoint.username());
            toolArgs.add("-d");
            toolArgs.add(endpoint.database());

            ProcessResult result;
            if (mode == Mode.LOCAL) {
                toolArgs.add(dumpFile.toAbsolutePath().toString());
                result = execCapturingStdout(toolArgs, password, null);
            } else {
                result = execCapturingStdout(toolArgs, password, dumpFile);
            }
            if (result.exitCode() != 0) {
                String sanitizedErr = sanitizeStderr(result.stderr(), password);
                org.jboss.logging.Logger.getLogger(PluginDbPgToolRunner.class)
                        .warnf("pg_restore failed exit_code=%d target_schema=%s detail=%s",
                                result.exitCode(), targetSchema, sanitizedErr);
                throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_RESTORE_EXECUTION_FAILED,
                        "pg_restore exited with a non-zero status",
                        Map.of("exit_code", result.exitCode(), "target_schema", targetSchema));
            }
        } finally {
            if (containerTocPath != null) {
                deleteContainerFileQuietly(containerTocPath);
            }
        }
    }

    private ToolVersion requireToolVersion(String binary, String logicalTool) {
        List<String> args = List.of(binary, "--version");
        ProcessResult result = execCapturingStdout(args, null, null);
        if (result.exitCode() != 0) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_TOOL_UNAVAILABLE,
                    logicalTool + " binary is unavailable", Map.of("tool", logicalTool));
        }
        String out = new String(result.stdout(), StandardCharsets.UTF_8).trim();
        Matcher matcher = VERSION_PATTERN.matcher(out);
        if (!matcher.find()) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_TOOL_UNAVAILABLE,
                    logicalTool + " version output could not be parsed", Map.of("tool", logicalTool));
        }
        int major = Integer.parseInt(matcher.group(1));
        String version = matcher.group(1) + "." + matcher.group(2);
        if (major != expectedMajorVersion) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_TOOL_VERSION_MISMATCH,
                    logicalTool + " major version does not match PostgreSQL " + expectedMajorVersion,
                    Map.of("tool", logicalTool, "expected_major", expectedMajorVersion, "actual_version", version));
        }
        return new ToolVersion(logicalTool, version, major);
    }

    private void copySmallFileIntoContainer(Path localFile, String containerPath) {
        List<String> cmd = List.of("docker", "exec", "-i", dockerContainer,
                "sh", "-c", "cat > \"$1\"", "_", containerPath);
        ProcessResult result = runRawProcess(cmd, null, localFile, null);
        if (result.exitCode() != 0) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_RESTORE_EXECUTION_FAILED,
                    "Failed to stage filtered TOC list in PostgreSQL tool container", Map.of());
        }
    }

    private void deleteContainerFileQuietly(String containerPath) {
        try {
            List<String> cmd = List.of("docker", "exec", dockerContainer, "rm", "-f", containerPath);
            runRawProcess(cmd, null, null, null);
        } catch (RuntimeException ignored) {
            // best-effort cleanup
        }
    }

    private ProcessResult execCapturingStdout(List<String> toolArgs, String pgPassword, Path stdinFile) {
        List<String> command = wrapCommand(toolArgs, pgPassword != null, stdinFile != null);
        return runRawProcess(command, pgPassword, stdinFile, null);
    }

    private ProcessResult execCapturingStdoutToFile(List<String> toolArgs, String pgPassword,
                                                    Path stdinFile, Path stdoutFile) {
        List<String> command = wrapCommand(toolArgs, pgPassword != null, stdinFile != null);
        return runRawProcess(command, pgPassword, stdinFile, stdoutFile);
    }

    private List<String> wrapCommand(List<String> toolArgs, boolean withPassword, boolean withStdin) {
        if (mode == Mode.LOCAL) {
            return toolArgs;
        }
        List<String> wrapped = new ArrayList<>();
        wrapped.add("docker");
        wrapped.add("exec");
        if (withStdin) {
            wrapped.add("-i");
        }
        if (withPassword) {
            // Pass ONLY the variable name to docker exec: Docker reads the value
            // from ProcessBuilder.environment(), so PGPASSWORD never appears in argv.
            wrapped.add("-e");
            wrapped.add("PGPASSWORD");
        }
        wrapped.add(dockerContainer);
        wrapped.addAll(toolArgs);
        return wrapped;
    }

    private ProcessResult runRawProcess(List<String> command, String pgPassword,
                                        Path stdinFile, Path stdoutFile) {
        ProcessBuilder pb = new ProcessBuilder(command);
        if (pgPassword != null) {
            pb.environment().put("PGPASSWORD", pgPassword);
        } else {
            pb.environment().remove("PGPASSWORD");
        }
        if (stdinFile != null) {
            pb.redirectInput(stdinFile.toFile());
        }
        if (stdoutFile != null) {
            pb.redirectOutput(stdoutFile.toFile());
        }
        Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_TOOL_UNAVAILABLE,
                    "PostgreSQL CLI tool could not be started", Map.of());
        }

        ByteArrayOutputStream stdoutBuf = new ByteArrayOutputStream();
        ByteArrayOutputStream stderrBuf = new ByteArrayOutputStream();
        Thread outReader = null;
        if (stdoutFile == null) {
            outReader = Thread.ofVirtual().start(() -> drainQuietly(process.getInputStream(), stdoutBuf));
        }
        Thread errReader = Thread.ofVirtual().start(() -> drainQuietly(process.getErrorStream(), stderrBuf));
        try {
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new ApiException(504, PluginDbErrorCode.PLUGIN_DB_BACKUP_TIMEOUT,
                        "PostgreSQL CLI tool timed out", Map.of("timeout_seconds", timeoutSeconds));
            }
            if (outReader != null) {
                outReader.join(2000L);
            }
            errReader.join(2000L);
            return new ProcessResult(process.exitValue(), stdoutBuf.toByteArray(), stderrBuf.toByteArray());
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_BACKUP_TIMEOUT,
                    "PostgreSQL CLI tool execution was interrupted", Map.of());
        }
    }

    private static String sanitizeStderr(byte[] stderr, String secret) {
        if (stderr == null || stderr.length == 0) {
            return "";
        }
        String text = new String(stderr, StandardCharsets.UTF_8).replace('\r', ' ').replace('\n', ' ').trim();
        if (secret != null && !secret.isBlank()) {
            text = text.replace(secret, "<redacted>");
        }
        return text.length() > 500 ? text.substring(0, 500) + "..." : text;
    }

    private static void drainQuietly(InputStream in, OutputStream out) {
        try (InputStream stream = in) {
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = stream.read(buf)) >= 0) {
                out.write(buf, 0, n);
            }
        } catch (IOException ignored) {
            // process closed
        }
    }

    private String effectiveHost(String host) {
        if (mode == Mode.DOCKER_EXEC && ("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)
                || dockerContainer.equalsIgnoreCase(host) || "postgres-primary".equalsIgnoreCase(host))) {
            return "127.0.0.1";
        }
        return host;
    }

    private int effectivePort(PluginDbEndpoint endpoint) {
        if (mode == Mode.DOCKER_EXEC && ("localhost".equalsIgnoreCase(endpoint.host())
                || "127.0.0.1".equals(endpoint.host()))) {
            return 5432;
        }
        return endpoint.port();
    }

    private static Mode parseMode(String value) {
        if (value != null && "DOCKER_EXEC".equalsIgnoreCase(value.trim())) {
            return Mode.DOCKER_EXEC;
        }
        return Mode.LOCAL;
    }

    private static void requireIdentifier(String value, String field) {
        if (value == null || !IDENTIFIER.matcher(value).matches()) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Invalid PostgreSQL identifier for " + field, Map.of("field", field));
        }
    }

    private static void requireHost(String host) {
        if (host == null || !HOST_PATTERN.matcher(host).matches()) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Invalid PostgreSQL host", Map.of("field", "host"));
        }
    }

    private record ProcessResult(int exitCode, byte[] stdout, byte[] stderr) {}

    private record ParsedTocEntry(String desc, String schema, String name, String rawRemainder) {}

    private static ParsedTocEntry parseTocLine(String line) {
        int semi = line.indexOf(';');
        if (semi <= 0) {
            return null;
        }
        String rest = line.substring(semi + 1).trim();
        // Format: <tableOid> <oid> <DESC...> <schema> <name> <owner>
        String[] tokens = rest.split("\\s+");
        if (tokens.length < 5) {
            return null;
        }
        // tokens[0]=tableOid, tokens[1]=oid
        int descStart = 2;
        String desc;
        int schemaIdx;
        if (tokens.length >= 6 && (
                ("MATERIALIZED".equalsIgnoreCase(tokens[descStart]) && "VIEW".equalsIgnoreCase(tokens[descStart + 1]))
                || ("TABLE".equalsIgnoreCase(tokens[descStart]) && "DATA".equalsIgnoreCase(tokens[descStart + 1]))
                || ("SEQUENCE".equalsIgnoreCase(tokens[descStart]) && "SET".equalsIgnoreCase(tokens[descStart + 1]))
                || ("SEQUENCE".equalsIgnoreCase(tokens[descStart]) && "OWNED".equalsIgnoreCase(tokens[descStart + 1]))
                || ("DEFAULT".equalsIgnoreCase(tokens[descStart]) && "ACL".equalsIgnoreCase(tokens[descStart + 1]))
                || ("FK".equalsIgnoreCase(tokens[descStart]) && "CONSTRAINT".equalsIgnoreCase(tokens[descStart + 1])))) {
            if ("SEQUENCE".equalsIgnoreCase(tokens[descStart]) && "OWNED".equalsIgnoreCase(tokens[descStart + 1])
                    && tokens.length >= 7 && "BY".equalsIgnoreCase(tokens[descStart + 2])) {
                desc = "SEQUENCE OWNED BY";
                schemaIdx = descStart + 3;
            } else {
                desc = tokens[descStart].toUpperCase(Locale.ROOT) + " "
                        + tokens[descStart + 1].toUpperCase(Locale.ROOT);
                schemaIdx = descStart + 2;
            }
        } else {
            desc = tokens[descStart].toUpperCase(Locale.ROOT);
            schemaIdx = descStart + 1;
        }
        if (schemaIdx + 1 >= tokens.length) {
            return null;
        }
        String schema = tokens[schemaIdx];
        String name = tokens[schemaIdx + 1];
        return new ParsedTocEntry(desc, schema, name, rest);
    }

    private static boolean isContractViewEntry(ParsedTocEntry entry) {
        String desc = entry.desc();
        if ("VIEW".equals(desc) || "MATERIALIZED VIEW".equals(desc)
                || "RULE".equals(desc) || "ACL".equals(desc)) {
            if (CONTRACT_VIEW_NAME.matcher(stripQuotes(entry.name())).matches()) {
                return true;
            }
        }
        if ("COMMENT".equals(desc) || "ACL".equals(desc) || "DEFAULT ACL".equals(desc)) {
            for (String token : entry.rawRemainder().split("\\s+")) {
                if (CONTRACT_VIEW_NAME.matcher(stripQuotes(token)).matches()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String stripQuotes(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }
}
