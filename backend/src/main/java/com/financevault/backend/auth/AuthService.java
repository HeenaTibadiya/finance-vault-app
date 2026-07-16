package com.financevault.backend.auth;

import com.financevault.backend.auth.dto.AuthResponse;
import com.financevault.backend.auth.dto.ForgotPasswordRequest;
import com.financevault.backend.auth.dto.LoginRequest;
import com.financevault.backend.auth.dto.LoginResponse;
import com.financevault.backend.auth.dto.RegisterRequest;
import com.financevault.backend.auth.dto.ResetPasswordRequest;
import com.financevault.backend.auth.dto.TwoFactorChallengeRequest;
import com.financevault.backend.auth.dto.TwoFactorSetupResponse;
import com.financevault.backend.auth.dto.TwoFactorStatusResponse;
import com.financevault.backend.auth.dto.UserProfileDto;
import com.financevault.backend.common.AccountLockedException;
import com.financevault.backend.common.DuplicateEmailException;
import com.financevault.backend.common.InvalidTwoFactorCodeException;
import com.financevault.backend.common.ResourceNotFoundException;
import com.financevault.backend.email.EmailService;
import com.financevault.backend.finance.DefaultCategorySeeder;
import com.financevault.backend.security.JwtService;
import com.financevault.backend.security.TotpService;
import com.financevault.backend.vault.EncryptionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.time.temporal.ChronoUnit;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordResetTokenService passwordResetTokenService;
    private final EncryptionService encryptionService;
    private final TotpService totpService;
    private final EmailService emailService;
    private final DefaultCategorySeeder defaultCategorySeeder;
    private final int maxFailedLoginAttempts;
    private final long lockoutMinutes;
    private final String totpIssuer;
    private final String frontendUrl;

    public AuthService(UserRepository userRepository,
                        PasswordEncoder passwordEncoder,
                        JwtService jwtService,
                        RefreshTokenService refreshTokenService,
                        PasswordResetTokenService passwordResetTokenService,
                        EncryptionService encryptionService,
                        TotpService totpService,
                        EmailService emailService,
                        DefaultCategorySeeder defaultCategorySeeder,
                        @Value("${app.security.max-failed-login-attempts}") int maxFailedLoginAttempts,
                        @Value("${app.security.lockout-minutes}") long lockoutMinutes,
                        @Value("${app.security.totp-issuer}") String totpIssuer,
                        @Value("${app.frontend-url}") String frontendUrl) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.passwordResetTokenService = passwordResetTokenService;
        this.encryptionService = encryptionService;
        this.totpService = totpService;
        this.emailService = emailService;
        this.defaultCategorySeeder = defaultCategorySeeder;
        this.maxFailedLoginAttempts = maxFailedLoginAttempts;
        this.lockoutMinutes = lockoutMinutes;
        this.totpIssuer = totpIssuer;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateEmailException(request.email());
        }

        String passwordHash = passwordEncoder.encode(request.password());
        String wrappedDek = encryptionService.generateWrappedDek();

        User user = new User(request.email(), passwordHash, request.displayName(), wrappedDek);
        user = userRepository.save(user);

        defaultCategorySeeder.seedDefaultCategories(user.getId());

        return buildAuthResponse(user);
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Incorrect email or password"));

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            long minutesLeft = Duration.between(Instant.now(), user.getLockedUntil()).toMinutes() + 1;
            throw new AccountLockedException("Account locked due to too many failed attempts. Try again in " + minutesLeft + " minute(s).");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            registerFailedAttempt(user);
            throw new BadCredentialsException("Incorrect email or password");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        if (user.isTwoFactorEnabled()) {
            String preAuthToken = jwtService.generateTwoFactorPendingToken(user.getId(), user.getEmail());
            return LoginResponse.twoFactorRequired(preAuthToken);
        }

        return LoginResponse.authenticated(buildAuthResponse(user));
    }

    @Transactional
    public AuthResponse completeTwoFactorChallenge(TwoFactorChallengeRequest request) {
        if (!jwtService.isValidTwoFactorPendingToken(request.preAuthToken())) {
            throw new BadCredentialsException("Session expired, please log in again");
        }

        User user = userRepository.findById(jwtService.extractUserId(request.preAuthToken()))
                .orElseThrow(() -> new BadCredentialsException("Session expired, please log in again"));

        if (!verifyTotpCode(user, request.code())) {
            throw new InvalidTwoFactorCodeException("Invalid verification code");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        var rotated = refreshTokenService.rotate(rawRefreshToken)
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired refresh token"));

        User user = userRepository.findById(rotated.userId())
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired refresh token"));

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        return new AuthResponse(accessToken, jwtService.getExpirationSeconds(), rotated.rawToken(), UserProfileDto.from(user));
    }

    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    /** Always succeeds from the caller's point of view - never reveals whether the email is registered. */
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            String rawToken = passwordResetTokenService.issue(user.getId());
            String resetLink = frontendUrl + "/reset-password?token=" + rawToken;
            emailService.sendPasswordResetEmail(user.getEmail(), resetLink);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        UUID userId = passwordResetTokenService.consume(request.token())
                .orElseThrow(() -> new IllegalArgumentException("This reset link is invalid or has expired"));

        User user = requireManagedUser(userId);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        // A password reset should sign the user out everywhere else, same as changing it deliberately.
        refreshTokenService.revokeAllForUser(userId);
    }

    @Transactional
    public TwoFactorSetupResponse setupTwoFactor(UUID userId) {
        User user = requireManagedUser(userId);
        String secret = totpService.generateSecret();
        SecretKey dek = resolveDek(user);

        user.setTotpSecretEncrypted(encryptionService.encrypt(secret, dek));

        String otpAuthUri = totpService.buildOtpAuthUri(secret, user.getEmail(), totpIssuer);
        return new TwoFactorSetupResponse(secret, otpAuthUri);
    }

    @Transactional
    public void confirmTwoFactor(UUID userId, String code) {
        User user = requireManagedUser(userId);
        if (user.getTotpSecretEncrypted() == null) {
            throw new IllegalArgumentException("Call 2FA setup first");
        }
        if (!verifyTotpCode(user, code)) {
            throw new InvalidTwoFactorCodeException("Invalid verification code");
        }
        user.setTwoFactorEnabled(true);
    }

    @Transactional
    public void disableTwoFactor(UUID userId, String code) {
        User user = requireManagedUser(userId);
        if (!user.isTwoFactorEnabled()) {
            throw new IllegalArgumentException("Two-factor authentication is not enabled");
        }
        if (!verifyTotpCode(user, code)) {
            throw new InvalidTwoFactorCodeException("Invalid verification code");
        }
        user.setTwoFactorEnabled(false);
        user.setTotpSecretEncrypted(null);
    }

    @Transactional(readOnly = true)
    public TwoFactorStatusResponse getTwoFactorStatus(UUID userId) {
        return new TwoFactorStatusResponse(requireManagedUser(userId).isTwoFactorEnabled());
    }

    private User requireManagedUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private boolean verifyTotpCode(User user, String code) {
        SecretKey dek = resolveDek(user);
        String secret = encryptionService.decrypt(user.getTotpSecretEncrypted(), dek);
        return totpService.verifyCode(secret, code);
    }

    private void registerFailedAttempt(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);

        if (attempts >= maxFailedLoginAttempts) {
            user.setLockedUntil(Instant.now().plus(lockoutMinutes, ChronoUnit.MINUTES));
            user.setFailedLoginAttempts(0);
        }
    }

    private SecretKey resolveDek(User user) {
        return encryptionService.unwrapDek(user.getDekEncrypted());
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = refreshTokenService.issue(user.getId());
        return new AuthResponse(accessToken, jwtService.getExpirationSeconds(), refreshToken, UserProfileDto.from(user));
    }
}
