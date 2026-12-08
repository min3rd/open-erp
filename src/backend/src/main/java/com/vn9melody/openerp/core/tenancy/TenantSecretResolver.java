package com.vn9melody.openerp.core.tenancy;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Locale;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Resolves the credential for a dedicated tenant database without ever writing
 * the secret value to logs (ADR-S19-005 / DES-DB-S19-001).
 *
 * <p>Supported references:</p>
 * <ul>
 *   <li>{@code secret://env/<VAR>} — {@code <VAR>} holds {@code username:password};
 *       missing variables fail closed.</li>
 *   <li>{@code secret://openerp/dedicated/<tenantId>} — local/dev fallback to
 *       {@code openerp.datasource.dedicated.username/password}; production must
 *       use the env reference or a secret-manager reference understood by the
 *       deployment.</li>
 * </ul>
 *
 * <p>Any other reference fails closed. {@link Credentials#toString()} is
 * redacted so an accidental {@code log.debugf("%s", credentials)} cannot leak
 * the password.</p>
 */
@ApplicationScoped
public class TenantSecretResolver {

    static final String ENV_PREFIX = "secret://env/";
    static final String LOCAL_DEDICATED_PREFIX = "secret://openerp/dedicated/";

    @ConfigProperty(name = "openerp.datasource.dedicated.username")
    Optional<String> localUsername;

    @ConfigProperty(name = "openerp.datasource.dedicated.password")
    Optional<String> localPassword;

    public Credentials resolve(String secretRef) {
        if (secretRef == null || secretRef.isBlank()) {
            throw new IllegalStateException("A dedicated tenant database requires a credential secret reference");
        }
        String ref = secretRef.trim();
        if (ref.startsWith(ENV_PREFIX)) {
            return resolveEnvironment(ref.substring(ENV_PREFIX.length()));
        }
        if (ref.startsWith(LOCAL_DEDICATED_PREFIX)) {
            String username = localUsername.orElse("");
            String password = localPassword.orElse("");
            if (username.isBlank() || password.isBlank()) {
                throw new IllegalStateException(
                    "Dedicated tenant credentials are not configured for the local secret reference");
            }
            return new Credentials(username, password);
        }
        throw new IllegalStateException("Unsupported tenant database secret reference scheme");
    }

    private Credentials resolveEnvironment(String variableName) {
        String name = variableName == null ? "" : variableName.trim();
        if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalStateException("Invalid tenant database secret environment variable name");
        }
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Tenant database secret is not available in the environment");
        }
        int separator = value.indexOf(':');
        if (separator <= 0 || separator == value.length() - 1) {
            throw new IllegalStateException(
                "Tenant database secret must use the username:password format");
        }
        String username = value.substring(0, separator);
        String password = value.substring(separator + 1);
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                "Tenant database secret must use the username:password format");
        }
        return new Credentials(username, password);
    }

    public record Credentials(String username, String password) {
        @Override
        public String toString() {
            return "Credentials[username=" + redactUsername(username) + ", password=REDACTED]";
        }

        private static String redactUsername(String value) {
            if (value == null || value.isBlank()) {
                return "REDACTED";
            }
            String normalized = value.toLowerCase(Locale.ROOT);
            return normalized.length() <= 2 ? "**" : normalized.charAt(0) + "***" + normalized.charAt(normalized.length() - 1);
        }
    }
}
