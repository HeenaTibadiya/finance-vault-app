package com.financevault.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/**
 * One-time password-reset tokens. Only a SHA-256 hash of the raw token is ever persisted,
 * mirroring RefreshTokenService's approach - the raw token exists only in the emailed link.
 */
@Service
public class PasswordResetTokenService {

    private final PasswordResetTokenRepository repository;
    private final long expirationMinutes;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetTokenService(PasswordResetTokenRepository repository,
                                      @Value("${app.security.password-reset-expiration-minutes}") long expirationMinutes) {
        this.repository = repository;
        this.expirationMinutes = expirationMinutes;
    }

    @Transactional
    public String issue(UUID userId) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        PasswordResetToken entity = new PasswordResetToken(
                userId, hash(rawToken), Instant.now().plus(expirationMinutes, ChronoUnit.MINUTES));
        repository.save(entity);

        return rawToken;
    }

    @Transactional
    public Optional<UUID> consume(String rawToken) {
        Optional<PasswordResetToken> existing = repository.findByTokenHash(hash(rawToken));

        if (existing.isEmpty() || existing.get().isUsed() || existing.get().getExpiresAt().isBefore(Instant.now())) {
            return Optional.empty();
        }

        PasswordResetToken token = existing.get();
        token.setUsed(true);
        return Optional.of(token.getUserId());
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash password reset token", ex);
        }
    }
}
