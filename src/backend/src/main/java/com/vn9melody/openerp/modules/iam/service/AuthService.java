package com.vn9melody.openerp.modules.iam.service;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import jakarta.transaction.Transactional;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jboss.logging.Logger;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.audit.AuditTrail;
import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.enums.AccountStatus;
import com.vn9melody.openerp.core.enums.PlatformAction;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.enums.TenantType;
import com.vn9melody.openerp.core.enums.TenantStatus;
import com.vn9melody.openerp.core.enums.UserRole;
import com.vn9melody.openerp.core.security.*;
import com.vn9melody.openerp.modules.iam.dto.*;
import com.vn9melody.openerp.modules.iam.dto.response.*;
import com.vn9melody.openerp.modules.iam.model.*;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxEventType;
import com.vn9melody.openerp.modules.eventhub.outbox.OutboxService;
import com.vn9melody.openerp.modules.platform.service.PlatformLoginService;
import com.vn9melody.openerp.modules.plugin.service.PluginProvisioningService;

@ApplicationScoped
public class AuthService {
    private static final Logger LOG = Logger.getLogger(AuthService.class);
    private static final long ACCESS_TOKEN_TTL_SECONDS = 900;
    private static final long RESET_TOKEN_TTL_SECONDS = 900;
    private static final int RESET_TOKEN_BYTES = 32;
    private static final Pattern TENANT_SLUG_PATTERN = Pattern.compile("^[a-z0-9]([a-z0-9-]{1,62})$");
    private static final Set<String> RESERVED_TENANT_SLUGS = Set.of("api", "admin", "core", "www", "app");
    private final SecureRandom secureRandom = new SecureRandom();

    @Inject
    PasswordHashService passwordHashService;

    @Inject
    TotpService totpService;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    PluginProvisioningService pluginProvisioningService;

    @Inject
    EntityManager entityManager;

    @Inject
    TransactionSynchronizationRegistry transactionSynchronizationRegistry;

    @Inject
    SessionManager sessionManager;

    @Inject
    BruteForceService bruteForceService;

    @Inject
    VerificationOtpService verificationOtpService;

    @Inject
    PreAuthSessionService preAuthSessionService;

    @Inject
    TokenBlacklistService tokenBlacklistService;

    @Inject
    EmailNotificationService emailNotificationService;

    @Inject
    OutboxService outboxService;

    @Inject
    PlatformLoginService platformLoginService;

    @Inject
    AccountService accountService;

    @Inject
    RoleDataPolicyProvisioningService roleDataPolicyProvisioningService;

    @Inject
    SystemRoleAssigner systemRoleAssigner;

    @Inject
    SecurityContextService securityContextService;

    @Inject
    TenantSwitchRateLimiter tenantSwitchRateLimiter;

    @Inject
    AuditTrail auditTrail;

    @Transactional
    public PersonalRegisterResponse registerPersonal(PersonalRegisterRequest req) {
        if (User.findByEmail(req.email) != null) {
            Map<String, Object> params = new HashMap<>();
            params.put(ResponseKey.FIELD.getKey(), "email");
            List<ApiFieldError> errors = List.of(
                new ApiFieldError("email", ErrorCode.VALIDATION_EMAIL_DUPLICATE, new HashMap<>())
            );
            throw new ApiException(409, ErrorCode.AUTH_EMAIL_ALREADY_EXISTS, "Email is already taken", params, errors);
        }

        User user = new User();
        user.email = req.email.toLowerCase().trim();
        user.status = AccountStatus.PENDING_VERIFICATION;
        user.persist();

        UserCredential credential = new UserCredential();
        credential.user = user;
        credential.userId = user.id;
        credential.passwordHash = passwordHashService.hashPassword(req.password);
        credential.persist();

        UserProfile profile = new UserProfile();
        profile.user = user;
        profile.userId = user.id;
        profile.fullName = req.fullName.trim();
        profile.phone = req.phone;
        profile.persist();

        scheduleVerificationOtp(user);

        return new PersonalRegisterResponse(user.id.toString(), user.email, user.status);
    }

    @Transactional
    public VerifyEmailResponse verifyEmail(VerifyEmailRequest req) {
        User user = User.findByEmail(req.email);
        if (user == null || user.status != AccountStatus.PENDING_VERIFICATION) {
            throw new ApiException(400, ErrorCode.AUTH_OTP_INVALID_OR_EXPIRED, "Verification code invalid or expired");
        }

        if (!verificationOtpService.verifyOtp(user.id, req.otpCode)) {
            throw new ApiException(400, ErrorCode.AUTH_OTP_INVALID_OR_EXPIRED, "Verification code invalid or expired");
        }

        user.status = AccountStatus.ACTIVE;
        user.emailVerifiedAt = Instant.now();
        user.persist();

        String personalSlug = "u-" + user.id.toString().substring(0, 8);
        Tenant personalTenant = new Tenant();
        personalTenant.slug = personalSlug;
        personalTenant.name = "Không gian cá nhân";
        personalTenant.type = TenantType.PERSONAL;
        personalTenant.persist();
        bindTenantForProvisioning(personalTenant.id);

        // TASK-269 / BUG-53: the shared user-provisioning quota entry point.
        accountService.enforceUserQuota(personalTenant.id);

        UserTenant ut = new UserTenant();
        ut.id = new UserTenantId(user.id, personalTenant.id);
        ut.user = user;
        ut.tenant = personalTenant;
        ut.role = UserRole.TENANT_ADMIN;
        ut.isDefault = true;
        ut.persist();

        // TASK-271: user_roles is the single source of truth for the enforcement engine.
        systemRoleAssigner.assignSystemRole(personalTenant.id, user.id, SystemRoleAssigner.TENANT_ADMIN);
        roleDataPolicyProvisioningService.provisionAdminDefaults(personalTenant.id);

        return new VerifyEmailResponse(AccountStatus.ACTIVE, personalTenant.id.toString());
    }

    @Transactional
    public BusinessRegisterResponse registerBusiness(BusinessRegisterRequest req) {
        String slug = req.tenant.slug.toLowerCase().trim();
        if (Tenant.findBySlug(slug) != null) {
            Map<String, Object> params = new HashMap<>();
            params.put(ResponseKey.SLUG.getKey(), slug);
            List<ApiFieldError> errors = List.of(
                new ApiFieldError("slug", ErrorCode.VALIDATION_SLUG_DUPLICATE, new HashMap<>())
            );
            throw new ApiException(409, ErrorCode.AUTH_TENANT_SLUG_DUPLICATE, "Tenant slug is already taken", params, errors);
        }

        String adminEmail = req.admin.email.toLowerCase().trim();
        if (User.findByEmail(adminEmail) != null) {
            Map<String, Object> params = new HashMap<>();
            params.put(ResponseKey.FIELD.getKey(), "email");
            List<ApiFieldError> errors = List.of(
                new ApiFieldError("email", ErrorCode.VALIDATION_EMAIL_DUPLICATE, new HashMap<>())
            );
            throw new ApiException(409, ErrorCode.AUTH_EMAIL_ALREADY_EXISTS, "Email is already taken", params, errors);
        }

        Tenant tenant = new Tenant();
        tenant.slug = slug;
        tenant.name = req.tenant.name.trim();
        tenant.type = TenantType.BUSINESS;
        tenant.taxCode = req.tenant.taxCode;
        tenant.companySize = req.tenant.companySize;
        tenant.currency = req.tenant.currency != null ? req.tenant.currency : "VND";
        tenant.persist();
        bindTenantForProvisioning(tenant.id);

        // TASK-269 / BUG-53: quota is checked before the first membership is written.
        accountService.enforceUserQuota(tenant.id);

        User user = new User();
        user.email = adminEmail;
        user.status = AccountStatus.ACTIVE;
        user.emailVerifiedAt = Instant.now();
        user.persist();

        UserCredential cred = new UserCredential();
        cred.user = user;
        cred.userId = user.id;
        cred.passwordHash = passwordHashService.hashPassword(req.admin.password);
        cred.persist();

        UserProfile profile = new UserProfile();
        profile.user = user;
        profile.userId = user.id;
        profile.fullName = req.admin.fullName.trim();
        profile.persist();

        UserTenant ut = new UserTenant();
        ut.id = new UserTenantId(user.id, tenant.id);
        ut.user = user;
        ut.tenant = tenant;
        ut.role = UserRole.TENANT_ADMIN;
        ut.isDefault = true;
        ut.persist();

        // TASK-271: user_roles is the single source of truth for the enforcement engine.
        systemRoleAssigner.assignSystemRole(tenant.id, user.id, SystemRoleAssigner.TENANT_ADMIN);
        roleDataPolicyProvisioningService.provisionAdminDefaults(tenant.id);

        // TASK-307 / Gate Q5: apply system-default plugins to the new tenant.
        // Sprint 07: org-structure is an always-on locked default; its bootstrap
        // seeder provisions HQ/GENERAL + owner membership after deployment.
        // The tenant row must be committed first: the install saga runs in its own
        // transaction and references tenant_plugins.tenant_id.
        transactionSynchronizationRegistry.registerInterposedSynchronization(new Synchronization() {
            @Override
            public void beforeCompletion() {
                // no-op
            }

            @Override
            public void afterCompletion(int status) {
                if (status == Status.STATUS_COMMITTED) {
                    pluginProvisioningService.provisionDefaults(tenant.id);
                }
            }
        });

        scheduleBusinessWelcome(user, tenant);

        return new BusinessRegisterResponse(tenant.id.toString(), tenant.slug, user.id.toString(), UserRole.TENANT_ADMIN);
    }

    @Transactional
    public AuthResponse login(LoginRequest req, String device, String ipAddress) {
        String email = req.email.toLowerCase().trim();

        if (bruteForceService.isLocked(email)) {
            throwLockedException(bruteForceService.getRemainingLockSeconds(email));
        }

        User user = User.findByEmail(email);
        if (user != null) {
            UserCredential credential = UserCredential.findByUserId(user.id);
            if (credential != null && credential.lockedUntil != null && Instant.now().isBefore(credential.lockedUntil)) {
                throwLockedException(Duration.between(Instant.now(), credential.lockedUntil).getSeconds());
            }
        }

        if (user == null || user.status != AccountStatus.ACTIVE) {
            recordFailedLogin(email, user);
            throw new ApiException(401, ErrorCode.AUTH_INVALID_CREDENTIALS, "Invalid email or password");
        }

        UserCredential credential = UserCredential.findByUserId(user.id);
        if (credential == null || !passwordHashService.checkPassword(req.password, credential.passwordHash)) {
            recordFailedLogin(email, user);
            throw new ApiException(401, ErrorCode.AUTH_INVALID_CREDENTIALS, "Invalid email or password");
        }

        bruteForceService.resetAttempts(email);
        resetCredentialLock(credential);

        // BUG-65 / TASK-274: platform admins authenticate into the platform portal,
        // never through the tenant resolution flow.
        AuthResponse platformResponse = platformLoginService.tryLogin(user, device, ipAddress);
        if (platformResponse != null) {
            return platformResponse;
        }

        UserTwoFactor twoFactor = UserTwoFactor.findByUserId(user.id);
        if (twoFactor != null && Boolean.TRUE.equals(twoFactor.isEnabled)) {
            String jti = UUID.randomUUID().toString();
            preAuthSessionService.create(jti, user.id, "2FA_CHALLENGE");
            String preAuthToken = jwtTokenService.generatePreAuthToken(user.id, "2FA_CHALLENGE", jti);
            return AuthResponse.for2FaChallenge(preAuthToken);
        }

        return resolveTenantAndIssueToken(user, device, ipAddress);
    }

    @Transactional
    public AuthResponse resolveTenantAndIssueToken(User user, String device, String ipAddress) {
        List<UserTenant> userTenants = UserTenant.listByUserId(user.id);

        if (userTenants.isEmpty()) {
            Tenant personalTenant = new Tenant();
            personalTenant.slug = "u-" + user.id.toString().substring(0, 8);
            personalTenant.name = "Không gian cá nhân";
            personalTenant.type = TenantType.PERSONAL;
            personalTenant.persist();
            bindTenantForProvisioning(personalTenant.id);

            // TASK-269 / BUG-53: the shared user-provisioning quota entry point.
            accountService.enforceUserQuota(personalTenant.id);

            UserTenant ut = new UserTenant();
            ut.id = new UserTenantId(user.id, personalTenant.id);
            ut.user = user;
            ut.tenant = personalTenant;
            ut.role = UserRole.TENANT_ADMIN;
            ut.isDefault = true;
            ut.persist();
            systemRoleAssigner.assignSystemRole(personalTenant.id, user.id, SystemRoleAssigner.TENANT_ADMIN);
            roleDataPolicyProvisioningService.provisionAdminDefaults(personalTenant.id);
            userTenants = List.of(ut);
        }

        if (userTenants.size() == 1) {
            UserTenant ut = userTenants.get(0);
            return issueTokensForTenant(user, ut.tenant, ut.role != null ? ut.role.name() : "MEMBER", device, ipAddress);
        }

        String jti = UUID.randomUUID().toString();
        preAuthSessionService.create(jti, user.id, "SELECT_TENANT");
        String preAuthToken = jwtTokenService.generatePreAuthToken(user.id, "SELECT_TENANT", jti);
        List<TenantItemResponse> tenantsList = new ArrayList<>();
        for (UserTenant ut : userTenants) {
            tenantsList.add(new TenantItemResponse(
                ut.tenant.id.toString(),
                ut.tenant.name,
                ut.tenant.slug,
                ut.role != null ? ut.role.name() : "MEMBER",
                ut.isDefault != null && ut.isDefault
            ));
        }

        return AuthResponse.forTenantSelection(preAuthToken, tenantsList);
    }

    @Transactional
    public AuthResponse selectTenant(UUID userId, UUID tenantId, String device, String ipAddress, String preAuthJti) {
        User user = User.findById(userId);
        if (user == null) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "User not found");
        }

        UserTenant ut = UserTenant.findByUserAndTenant(userId, tenantId);
        if (ut == null) {
            throw new ApiException(403, ErrorCode.FORBIDDEN, "User does not belong to selected tenant");
        }

        AuthResponse response = issueTokensForTenant(user, ut.tenant, ut.role != null ? ut.role.name() : "MEMBER", device, ipAddress);
        preAuthSessionService.delete(preAuthJti);
        return response;
    }

    @Transactional
    public AuthResponse switchTenant(UUID userId, String currentSessionId, UUID tenantId,
                                     String device, String ipAddress) {
        tenantSwitchRateLimiter.check(userId);
        User user = User.findById(userId);
        if (user == null) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "User not found");
        }
        UserTenant ut = UserTenant.findByUserAndTenant(userId, tenantId);
        if (ut == null) {
            throw new ApiException(403, ErrorCode.AUTH_TENANT_ACCESS_DENIED,
                "User does not belong to selected tenant");
        }
        if (ut.tenant.status != TenantStatus.ACTIVE && ut.tenant.status != TenantStatus.TRIAL) {
            throw new ApiException(403, ErrorCode.AUTH_TENANT_SUSPENDED,
                "Tenant is not available for switching");
        }

        AuthResponse response = issueTokensForTenant(
            user, ut.tenant, ut.role != null ? ut.role.name() : "MEMBER", device, ipAddress);
        if (currentSessionId != null && !currentSessionId.isBlank()) {
            sessionManager.revokeSession(userId, currentSessionId);
        }
        try {
            auditTrail.recordSuccess(tenantId, PlatformAction.AUTH_TENANT_SWITCHED,
                "user_tenant", userId, Map.of("session_id", response.sessionId()));
        } catch (RuntimeException e) {
            LOG.warnf("Cannot audit tenant switch for %s/%s: %s", tenantId, userId, e.getMessage());
        }
        return response;
    }

    public List<TenantItemResponse> listSwitchableTenants(UUID userId) {
        return UserTenant.listByUserId(userId).stream()
            .filter(ut -> ut.tenant != null
                && (ut.tenant.status == TenantStatus.ACTIVE || ut.tenant.status == TenantStatus.TRIAL))
            .map(ut -> new TenantItemResponse(
                ut.tenant.id.toString(),
                ut.tenant.name,
                ut.tenant.slug,
                ut.role != null ? ut.role.name() : "MEMBER",
                ut.isDefault != null && ut.isDefault))
            .toList();
    }

    private AuthResponse issueTokensForTenant(User user, Tenant tenant, String role, String device, String ipAddress) {
        String sessionId = sessionManager.createSession(user.id, device, ipAddress);
        Set<String> permissions = resolvePermissionsForToken(tenant.id, user.id);
        String accessToken = jwtTokenService.generateAccessToken(
            user.id, user.email, tenant.id, role, sessionId, permissions);
        String refreshToken = jwtTokenService.generateRefreshToken(user.id, tenant.id, role, sessionId);

        UserProfile profile = UserProfile.findByUserId(user.id);
        String rbacRole = resolveRbacRole(tenant.id, user.id);

        AuthUserInfo userInfo = new AuthUserInfo(
            user.id.toString(),
            user.email,
            profile != null ? profile.fullName : "",
            tenant.id.toString(),
            tenant.name,
            tenant.slug,
            role,
            rbacRole
        );

        return AuthResponse.forSuccess(accessToken, refreshToken, sessionId, (int) ACCESS_TOKEN_TTL_SECONDS, userInfo);
    }

    /**
     * Resolves the functional permission codes embedded in the tenant access token
     * (TASK-267 Wave 3). A context resolution failure must never block login: fall
     * back to an empty set and log, the enforcement layer re-resolves from the DB.
     */
    private Set<String> resolvePermissionsForToken(UUID tenantId, UUID userId) {
        if (tenantId == null || userId == null) {
            return Set.of();
        }
        try {
            return securityContextService.getContext(tenantId, userId).functionalPermissions();
        } catch (Exception e) {
            LOG.warnf("Could not resolve functional permissions for token of %s/%s: %s",
                tenantId, userId, e.getMessage());
            return Set.of();
        }
    }

    /** First RBAC role code for the tenant header chip; falls back to the membership role. */
    private String resolveRbacRole(UUID tenantId, UUID userId) {
        if (tenantId == null || userId == null) {
            return null;
        }
        try {
            return securityContextService.getContext(tenantId, userId).roleCodes().stream()
                .sorted()
                .findFirst()
                .orElse(null);
        } catch (Exception e) {
            LOG.warnf("Could not resolve RBAC role for %s/%s: %s", tenantId, userId, e.getMessage());
            return null;
        }
    }

    @Transactional
    public RefreshTokenResponse refresh(String refreshToken) {
        JsonWebToken jwt;
        try {
            jwt = jwtTokenService.parseToken(refreshToken);
        } catch (Exception e) {
            throw new ApiException(401, ErrorCode.AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED, "Refresh token is invalid or revoked");
        }

        if (!JwtTokenService.TYPE_REFRESH.equals(jwt.getClaim("type"))) {
            throw new ApiException(401, ErrorCode.AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED, "Refresh token is invalid or revoked");
        }

        UUID userId;
        try {
            userId = UUID.fromString(jwt.getSubject());
        } catch (Exception e) {
            throw new ApiException(401, ErrorCode.AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED, "Refresh token is invalid or revoked");
        }

        String sessionId = jwt.getClaim("session_id");
        if (sessionId == null || !sessionManager.isSessionActive(userId, sessionId)) {
            throw new ApiException(401, ErrorCode.AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED, "Refresh token is invalid or revoked");
        }

        User user = User.findById(userId);
        if (user == null || user.status != AccountStatus.ACTIVE) {
            throw new ApiException(401, ErrorCode.AUTH_REFRESH_TOKEN_INVALID_OR_REVOKED, "Refresh token is invalid or revoked");
        }

        String tenantIdClaim = jwt.getClaim("tenant_id");
        UUID tenantId = tenantIdClaim != null ? UUID.fromString(tenantIdClaim) : null;
        String role = jwt.getClaim("role");

        Set<String> permissions = resolvePermissionsForToken(tenantId, userId);
        String accessToken = jwtTokenService.generateAccessToken(
            userId, user.email, tenantId, role, sessionId, permissions);
        return new RefreshTokenResponse(accessToken, (int) ACCESS_TOKEN_TTL_SECONDS);
    }

    public void logout(UUID userId, String sessionId, String jti, long ttlSeconds) {
        sessionManager.revokeSession(userId, sessionId);
        tokenBlacklistService.blacklist(jti, ttlSeconds);
    }

    @Transactional
    public void resendVerification(String email) {
        User user = User.findByEmail(email);
        if (user == null || user.status != AccountStatus.PENDING_VERIFICATION) {
            return;
        }

        if (!verificationOtpService.canResend(user.id)) {
            Map<String, Object> params = new HashMap<>();
            params.put(ResponseKey.RETRY_AFTER.getKey(), verificationOtpService.getResendRemainingSeconds(user.id));
            throw new ApiException(429, ErrorCode.AUTH_OTP_RESEND_TOO_SOON, "Please wait before requesting a new verification code", params);
        }

        verificationOtpService.markResent(user.id);
        scheduleVerificationOtp(user);
    }

    @Transactional
    public void forgotPassword(String email) {
        User user = User.findByEmail(email);
        if (user != null && user.status == AccountStatus.ACTIVE) {
            PasswordResetToken.delete("user.id = ?1 and usedAt is null", user.id);

            String rawToken = generateSecureToken();
            PasswordResetToken prt = new PasswordResetToken();
            prt.user = user;
            prt.tokenHash = totpService.sha256Hex(rawToken);
            prt.expiresAt = Instant.now().plusSeconds(RESET_TOKEN_TTL_SECONDS);
            prt.persist();

            schedulePasswordReset(user, rawToken);
        }
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            throw new ApiException(400, ErrorCode.AUTH_RESET_TOKEN_INVALID_OR_EXPIRED, "Reset token is invalid or has expired");
        }

        PasswordResetToken prt = PasswordResetToken.findValidToken(totpService.sha256Hex(token.trim()));
        if (prt == null) {
            throw new ApiException(400, ErrorCode.AUTH_RESET_TOKEN_INVALID_OR_EXPIRED, "Reset token is invalid or has expired");
        }

        User user = prt.user;
        UserCredential credential = UserCredential.findByUserId(user.id);
        if (credential != null) {
            credential.passwordHash = passwordHashService.hashPassword(newPassword);
            credential.passwordUpdatedAt = Instant.now();
            credential.failedLoginCount = 0;
            credential.lockedUntil = null;
            credential.persist();
        }

        prt.usedAt = Instant.now();
        prt.persist();

        sessionManager.revokeAllSessions(user.id);
        bruteForceService.resetAttempts(user.email);
    }

    private void recordFailedLogin(String email, User user) {
        bruteForceService.recordFailedAttempt(email);
        if (user == null) {
            return;
        }
        UUID userId = user.id;
        QuarkusTransaction.requiringNew().run(() -> {
            UserCredential credential = UserCredential.findByUserId(userId);
            if (credential != null) {
                int failedCount = (credential.failedLoginCount != null ? credential.failedLoginCount : 0) + 1;
                credential.failedLoginCount = failedCount;
                if (failedCount >= 5) {
                    credential.lockedUntil = Instant.now().plusSeconds(900);
                }
                credential.persist();
            }
        });
    }

    private void resetCredentialLock(UserCredential credential) {
        if (credential != null) {
            credential.failedLoginCount = 0;
            credential.lockedUntil = null;
            credential.persist();
        }
    }

    private void throwLockedException(long remainingSeconds) {
        Map<String, Object> params = new HashMap<>();
        params.put(ResponseKey.LOCKED_SECONDS.getKey(), remainingSeconds);
        throw new ApiException(423, ErrorCode.AUTH_ACCOUNT_LOCKED, "Account locked due to excessive failed attempts", params);
    }

    public String normalizeTenantSlug(String slug) {
        return slug == null ? null : slug.trim().toLowerCase();
    }

    public boolean isTenantSlugValid(String slug) {
        String normalized = normalizeTenantSlug(slug);
        if (normalized == null || normalized.isEmpty()) {
            return false;
        }
        return TENANT_SLUG_PATTERN.matcher(normalized).matches()
            && !RESERVED_TENANT_SLUGS.contains(normalized);
    }

    public boolean isTenantSlugAvailable(String slug) {
        String normalized = normalizeTenantSlug(slug);
        if (normalized == null || normalized.isEmpty()) {
            return false;
        }
        return Tenant.findBySlug(normalized) == null;
    }

    /**
     * Binds the newly-created tenant to the transaction-local GUC before any
     * RLS-protected provisioning row is written (roles/data policies/outbox).
     * Registration endpoints are whitelisted from {@code TenantGucFilter}, so
     * this is the first point where the new tenant id exists. The GUC disappears
     * on commit/rollback (BUG-301 follow-up; production may run as openerp_app).
     */
    private void bindTenantForProvisioning(UUID tenantId) {
        entityManager.createNativeQuery(
                "SELECT set_config('" + TenantGucSupport.CURRENT_TENANT_GUC + "', ?1, true), "
                    + "set_config('" + TenantGucSupport.LEGACY_TENANT_GUC + "', ?1, true)")
            .setParameter(1, tenantId.toString())
            .getSingleResult();
    }

    /**
     * OTP/welcome/reset emails must not be sent before the business transaction
     * commits. With the outbox enabled the relay owns delivery; otherwise a
     * transaction synchronization dispatches after commit. The OTP itself is
     * only written to Redis after commit, never inside a transaction that may
     * roll back.
     */
    private void scheduleVerificationOtp(User user) {
        if (outboxService.enabled()) {
            outboxService.enqueue(null, OutboxEventType.EMAIL_VERIFICATION_OTP, "user",
                    user.id.toString(),
                    Map.of("user_id", user.id.toString(), "email", user.email),
                    UUID.randomUUID().toString());
            return;
        }
        afterCommit(() -> {
            String otp = verificationOtpService.issueOtp(user.id);
            emailNotificationService.sendVerificationOtp(user.email, otp);
        });
    }

    private void scheduleBusinessWelcome(User user, Tenant tenant) {
        if (outboxService.enabled()) {
            outboxService.enqueue(tenant.id, OutboxEventType.EMAIL_BUSINESS_WELCOME, "tenant",
                    tenant.id.toString(),
                    Map.of("email", user.email, "tenant_name", tenant.name, "tenant_slug", tenant.slug),
                    UUID.randomUUID().toString());
            return;
        }
        afterCommit(() -> emailNotificationService.sendBusinessWelcomeEmail(
                user.email, tenant.name, tenant.slug));
    }

    private void schedulePasswordReset(User user, String rawToken) {
        if (outboxService.enabled()) {
            outboxService.enqueue(null, OutboxEventType.EMAIL_PASSWORD_RESET, "user",
                    user.id.toString(),
                    Map.of("email", user.email, "reset_token", rawToken),
                    UUID.randomUUID().toString());
            return;
        }
        afterCommit(() -> emailNotificationService.sendPasswordResetEmail(user.email, rawToken));
    }

    private void afterCommit(Runnable action) {
        try {
            transactionSynchronizationRegistry.registerInterposedSynchronization(new Synchronization() {
                @Override
                public void beforeCompletion() {
                    // no-op
                }

                @Override
                public void afterCompletion(int status) {
                    if (status != Status.STATUS_COMMITTED) {
                        return;
                    }
                    try {
                        action.run();
                    } catch (RuntimeException e) {
                        LOG.warnf("Post-commit notification failed: %s", e.getMessage());
                    }
                }
            });
        } catch (IllegalStateException e) {
            // No active transaction (direct unit invocation): deliver immediately.
            action.run();
        }
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[RESET_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
